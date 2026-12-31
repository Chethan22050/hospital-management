package com.medicare.service;

import com.medicare.dao.AppointmentDAO;
import com.medicare.dao.MedicalRecordDAO;
import com.medicare.exception.MedicareException;
import com.medicare.exception.ValidationException;
import com.medicare.model.Appointment;
import com.medicare.model.MedicalRecord;
import com.medicare.model.User;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.model.enums.Role;
import com.medicare.security.AuthorizationGuard;
import com.medicare.security.SessionContext;
import com.medicare.util.AuditLogger;
import com.medicare.util.InputValidator;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service layer for patient consultation records (diagnosis & prescription).
 */
public class MedicalRecordService {

    private final MedicalRecordDAO recordDAO = new MedicalRecordDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();

    public MedicalRecord saveConsultationRecord(int appointmentId, String diagnosis,
                                                String symptoms, String prescription,
                                                LocalDate followUpDate) throws MedicareException {
        Appointment appt = appointmentDAO.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found."));
        AuthorizationGuard.requireDoctorSelfOrAdmin(appt.getDoctorId());
        if (appt.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ValidationException("Cannot record consultation notes for a cancelled appointment.");
        }

        String cleanDiagnosis = InputValidator.requireNonBlank(diagnosis, "Diagnosis");
        String cleanPrescription = InputValidator.requireNonBlank(prescription, "Prescription");
        if (followUpDate != null && followUpDate.isBefore(LocalDate.now())) {
            throw new ValidationException("Follow-up date cannot be in the past.");
        }

        MedicalRecord record = new MedicalRecord(
                appt.getAppointmentId(),
                appt.getPatientId(),
                appt.getDoctorId(),
                cleanDiagnosis,
                symptoms != null ? symptoms.trim() : "",
                cleanPrescription,
                followUpDate
        );
        MedicalRecord saved = recordDAO.save(record);

        if (appt.getStatus() != AppointmentStatus.COMPLETED && appt.getStatus() != AppointmentStatus.CANCELLED) {
            appointmentDAO.updateStatus(appointmentId, AppointmentStatus.COMPLETED, "Consultation completed");
        }

        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "MEDICAL_RECORD_SAVED", "Appt=" + appt.getBookingCode());
        return saved;
    }

    public Optional<MedicalRecord> getByAppointmentId(int appointmentId) throws MedicareException {
        Appointment appt = appointmentDAO.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found."));
        AuthorizationGuard.requireAppointmentAccess(appt.getPatientId(), appt.getDoctorId());
        return recordDAO.findByAppointmentId(appointmentId);
    }

    public List<MedicalRecord> getRecordsForCurrentUser() throws MedicareException {
        User current = AuthorizationGuard.requireAuthenticated();
        if (current.getRole() == Role.ADMIN) {
            return recordDAO.findAll();
        }
        if (current.getRole() == Role.DOCTOR) {
            return recordDAO.findByDoctorId(SessionContext.getCurrentDoctorId());
        }
        return recordDAO.findByPatientId(SessionContext.getCurrentPatientId());
    }
}

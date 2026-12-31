package com.medicare.service;

import com.medicare.dao.AppointmentDAO;
import com.medicare.dao.DoctorAvailabilityDAO;
import com.medicare.dao.DoctorDAO;
import com.medicare.dao.PatientDAO;
import com.medicare.exception.MedicareException;
import com.medicare.exception.SchedulingConflictException;
import com.medicare.exception.ValidationException;
import com.medicare.model.Appointment;
import com.medicare.model.Doctor;
import com.medicare.model.DoctorAvailability;
import com.medicare.model.Patient;
import com.medicare.model.User;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.model.enums.Role;
import com.medicare.security.AuthorizationGuard;
import com.medicare.security.SessionContext;
import com.medicare.util.AuditLogger;
import com.medicare.util.InputValidator;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Core Appointment scheduling service.
 * Demonstrates Collections (TreeSet/List), Method Overloading, and Double-Booking Guards.
 */
public class AppointmentService {

    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final PatientDAO patientDAO = new PatientDAO();
    private final DoctorAvailabilityDAO availabilityDAO = new DoctorAvailabilityDAO();

    /**
     * Computes sorted available time slots for a doctor on a given date using TreeSet.
     */
    public List<LocalTime> getAvailableTimeSlots(int doctorId, LocalDate date) throws MedicareException {
        AuthorizationGuard.requireAuthenticated();
        if (date == null || date.isBefore(LocalDate.now())) {
            return List.of();
        }
        Optional<Doctor> docOpt = doctorDAO.findById(doctorId);
        if (docOpt.isEmpty() || !docOpt.get().isAvailable() || !docOpt.get().isActive()) {
            return List.of();
        }

        Optional<DoctorAvailability> scheduleOpt = availabilityDAO.findByDoctorAndDay(doctorId, date.getDayOfWeek());
        if (scheduleOpt.isEmpty() || !scheduleOpt.get().isActive()) {
            return List.of();
        }

        DoctorAvailability schedule = scheduleOpt.get();
        Set<LocalTime> bookedSlots = appointmentDAO.findBookedSlots(doctorId, date);
        Set<LocalTime> availableSlots = new TreeSet<>();

        LocalTime cursor = schedule.getStartTime();
        LocalTime nowTime = LocalTime.now();
        boolean isToday = date.equals(LocalDate.now());
        int step = Math.max(10, schedule.getSlotDurationMins());

        while (!cursor.plusMinutes(step).isAfter(schedule.getEndTime())) {
            boolean inPastToday = isToday && !cursor.isAfter(nowTime);
            if (!inPastToday && !bookedSlots.contains(cursor)) {
                availableSlots.add(cursor);
            }
            cursor = cursor.plusMinutes(step);
        }
        return new ArrayList<>(availableSlots);
    }

    /**
     * Method Overloading 1: Book appointment using default empty clinical notes.
     */
    public Appointment bookAppointment(int patientId, int doctorId, LocalDate date,
                                       LocalTime time, String reason) throws MedicareException {
        return bookAppointment(patientId, doctorId, date, time, reason, "");
    }

    /**
     * Method Overloading 2: Book appointment with explicit reason and notes.
     */
    public Appointment bookAppointment(int patientId, int doctorId, LocalDate date,
                                       LocalTime time, String reason, String notes) throws MedicareException {
        AuthorizationGuard.requirePatientSelfOrAdmin(patientId);
        InputValidator.validateFutureOrTodayDate(date, "Appointment Date");
        if (time == null) {
            throw new ValidationException("Please select an available time slot.");
        }
        String cleanReason = InputValidator.requireNonBlank(reason, "Visit Reason");

        Patient patient = patientDAO.findById(patientId)
                .orElseThrow(() -> new ValidationException("Selected patient does not exist."));
        if (!patient.isActive()) {
            throw new ValidationException("Patient account is inactive.");
        }

        Doctor doctor = doctorDAO.findById(doctorId)
                .orElseThrow(() -> new ValidationException("Selected doctor does not exist."));
        if (!doctor.isActive() || !doctor.isAvailable()) {
            throw new SchedulingConflictException("Dr. " + doctor.getFullName() + " is currently unavailable.");
        }

        List<LocalTime> openSlots = getAvailableTimeSlots(doctorId, date);
        if (!openSlots.contains(time)) {
            throw new SchedulingConflictException("Selected time slot is no longer available. Please pick another slot.");
        }

        if (appointmentDAO.isSlotBooked(doctorId, date, time)) {
            throw new SchedulingConflictException("Double booking prevented: this slot was just reserved.");
        }

        String bookingCode = appointmentDAO.generateNextBookingCode();
        Appointment appointment = new Appointment(
                bookingCode,
                patientId,
                doctorId,
                date,
                time,
                AppointmentStatus.CONFIRMED,
                cleanReason,
                notes != null ? notes.trim() : ""
        );
        Appointment saved = appointmentDAO.save(appointment);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "APPOINTMENT_BOOKED", saved.getBookingCode() + " Dr=" + doctor.getFullName());
        return saved;
    }

    public List<Appointment> getAppointmentsForCurrentUser() throws MedicareException {
        User current = AuthorizationGuard.requireAuthenticated();
        if (current.getRole() == Role.ADMIN) {
            return appointmentDAO.findAll();
        }
        if (current.getRole() == Role.DOCTOR) {
            return appointmentDAO.findByDoctorId(SessionContext.getCurrentDoctorId());
        }
        return appointmentDAO.findByPatientId(SessionContext.getCurrentPatientId());
    }

    public List<Appointment> getAppointmentsByPatient(int patientId) throws MedicareException {
        AuthorizationGuard.requirePatientAccess(patientId);
        return appointmentDAO.findByPatientId(patientId);
    }

    public List<Appointment> getAppointmentsByDoctor(int doctorId) throws MedicareException {
        AuthorizationGuard.requireDoctorSelfOrAdmin(doctorId);
        return appointmentDAO.findByDoctorId(doctorId);
    }

    public Appointment getAppointmentById(int appointmentId) throws MedicareException {
        Appointment appt = appointmentDAO.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found."));
        AuthorizationGuard.requireAppointmentAccess(appt.getPatientId(), appt.getDoctorId());
        return appt;
    }

    public void cancelAppointment(int appointmentId, String cancellationNote) throws MedicareException {
        Appointment appt = getAppointmentById(appointmentId);
        if (appt.getStatus() == AppointmentStatus.COMPLETED) {
            throw new ValidationException("Completed appointments cannot be cancelled.");
        }
        if (appt.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ValidationException("This appointment is already cancelled.");
        }
        String note = cancellationNote != null && !cancellationNote.isBlank()
                ? "Cancelled: " + cancellationNote.trim()
                : "Cancelled by " + SessionContext.getCurrentUser().getRole().getDisplayName();
        appointmentDAO.updateStatus(appointmentId, AppointmentStatus.CANCELLED, note);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "APPOINTMENT_CANCELLED", appt.getBookingCode());
    }

    public void updateAppointmentStatus(int appointmentId, AppointmentStatus newStatus, String notes)
            throws MedicareException {
        Appointment appt = appointmentDAO.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found."));
        AuthorizationGuard.requireDoctorSelfOrAdmin(appt.getDoctorId());
        if (newStatus == null) {
            throw new ValidationException("Appointment status is required.");
        }
        appointmentDAO.updateStatus(appointmentId, newStatus, notes != null && !notes.isBlank() ? notes.trim() : null);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "APPOINTMENT_STATUS_UPDATED", appt.getBookingCode() + " -> " + newStatus);
    }
}

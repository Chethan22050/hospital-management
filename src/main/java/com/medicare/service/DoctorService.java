package com.medicare.service;

import com.medicare.dao.DoctorAvailabilityDAO;
import com.medicare.dao.DoctorDAO;
import com.medicare.dao.UserDAO;
import com.medicare.exception.MedicareException;
import com.medicare.exception.ValidationException;
import com.medicare.model.Doctor;
import com.medicare.model.DoctorAvailability;
import com.medicare.model.enums.Role;
import com.medicare.security.AuthorizationGuard;
import com.medicare.security.PasswordHasher;
import com.medicare.security.SessionContext;
import com.medicare.util.AuditLogger;
import com.medicare.util.InputValidator;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/**
 * Service layer for Doctor management and weekly availability configuration.
 */
public class DoctorService {

    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final DoctorAvailabilityDAO availabilityDAO = new DoctorAvailabilityDAO();
    private final UserDAO userDAO = new UserDAO();

    public List<Doctor> getAllDoctors() throws MedicareException {
        AuthorizationGuard.requireAuthenticated();
        return doctorDAO.findAll();
    }

    public List<Doctor> getAvailableDoctors(String specialization) throws MedicareException {
        AuthorizationGuard.requireAuthenticated();
        return doctorDAO.findDoctors(specialization);
    }

    public List<Doctor> searchDoctors(String keyword) throws MedicareException {
        AuthorizationGuard.requireAuthenticated();
        return doctorDAO.search(keyword);
    }

    public List<String> getSpecializations() throws MedicareException {
        AuthorizationGuard.requireAuthenticated();
        return doctorDAO.findAllSpecializations();
    }

    public Doctor createDoctor(Doctor doctor, String plainPassword) throws MedicareException {
        AuthorizationGuard.requireRoles(Role.ADMIN);

        doctor.setUsername(InputValidator.validateUsername(doctor.getUsername()));
        doctor.setEmail(InputValidator.validateEmail(doctor.getEmail()));
        InputValidator.validatePassword(plainPassword);
        doctor.setFullName(InputValidator.requireNonBlank(doctor.getFullName(), "Doctor Name"));
        doctor.setSpecialization(InputValidator.requireNonBlank(doctor.getSpecialization(), "Specialization"));
        doctor.setQualification(InputValidator.requireNonBlank(doctor.getQualification(), "Qualification"));
        doctor.setPhone(InputValidator.validatePhone(doctor.getPhone()));
        doctor.setConsultationFee(InputValidator.validateNonNegativeMoney(doctor.getConsultationFee(), "Consultation Fee"));

        if (userDAO.existsByUsernameOrEmail(doctor.getUsername(), doctor.getEmail())) {
            throw new ValidationException("Username or Email already exists.");
        }

        doctor.setPasswordHash(PasswordHasher.hash(plainPassword));
        Doctor saved = doctorDAO.save(doctor);

        // Create default Mon-Sat morning/afternoon availability schedule automatically
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)) {
            DoctorAvailability avail = new DoctorAvailability(
                    saved.getDoctorId(),
                    day,
                    LocalTime.of(9, 30),
                    day == DayOfWeek.SATURDAY ? LocalTime.of(13, 30) : LocalTime.of(17, 0),
                    30,
                    true
            );
            availabilityDAO.save(avail);
        }

        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "DOCTOR_CREATED", "DoctorID=" + saved.getDoctorId() + " (" + saved.getFullName() + ")");
        return saved;
    }

    public void updateDoctor(Doctor doctor) throws MedicareException {
        if (doctor == null || doctor.getDoctorId() <= 0) {
            throw new ValidationException("Invalid doctor record.");
        }
        AuthorizationGuard.requireDoctorSelfOrAdmin(doctor.getDoctorId());

        doctor.setFullName(InputValidator.requireNonBlank(doctor.getFullName(), "Doctor Name"));
        doctor.setSpecialization(InputValidator.requireNonBlank(doctor.getSpecialization(), "Specialization"));
        doctor.setQualification(InputValidator.requireNonBlank(doctor.getQualification(), "Qualification"));
        doctor.setPhone(InputValidator.validatePhone(doctor.getPhone()));
        doctor.setEmail(InputValidator.validateEmail(doctor.getEmail()));
        doctor.setConsultationFee(InputValidator.validateNonNegativeMoney(doctor.getConsultationFee(), "Consultation Fee"));

        doctorDAO.update(doctor);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "DOCTOR_UPDATED", "DoctorID=" + doctor.getDoctorId());
    }

    public List<DoctorAvailability> getDoctorAvailability(int doctorId) throws MedicareException {
        AuthorizationGuard.requireAuthenticated();
        return availabilityDAO.findByDoctorId(doctorId);
    }

    public void saveAvailability(DoctorAvailability availability) throws MedicareException {
        if (availability == null || availability.getDoctorId() <= 0 || availability.getDayOfWeek() == null) {
            throw new ValidationException("Doctor and day of week are required.");
        }
        AuthorizationGuard.requireDoctorSelfOrAdmin(availability.getDoctorId());
        InputValidator.validateTimeRange(availability.getStartTime(), availability.getEndTime());
        if (availability.getSlotDurationMins() < 10 || availability.getSlotDurationMins() > 120) {
            throw new ValidationException("Slot duration must be between 10 and 120 minutes.");
        }
        availabilityDAO.save(availability);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "AVAILABILITY_UPDATED",
                "DoctorID=" + availability.getDoctorId() + " Day=" + availability.getDayOfWeek());
    }

    public void setDoctorAvailabilityFlag(int doctorId, boolean available) throws MedicareException {
        AuthorizationGuard.requireDoctorSelfOrAdmin(doctorId);
        Doctor doc = doctorDAO.findById(doctorId)
                .orElseThrow(() -> new ValidationException("Doctor not found."));
        doc.setAvailable(available);
        doctorDAO.update(doc);
        if (SessionContext.getCurrentUser() instanceof Doctor loggedIn && loggedIn.getDoctorId() == doctorId) {
            loggedIn.setAvailable(available);
        }
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "DOCTOR_STATUS_TOGGLED", "DoctorID=" + doctorId + " Available=" + available);
    }
}

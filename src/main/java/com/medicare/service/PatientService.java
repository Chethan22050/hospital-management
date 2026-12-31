package com.medicare.service;

import com.medicare.dao.PatientDAO;
import com.medicare.exception.MedicareException;
import com.medicare.exception.ValidationException;
import com.medicare.model.Patient;
import com.medicare.model.enums.Role;
import com.medicare.security.AuthorizationGuard;
import com.medicare.security.SessionContext;
import com.medicare.util.AuditLogger;
import com.medicare.util.InputValidator;
import java.util.List;

/**
 * Service layer for Patient operations with RBAC and ownership validation.
 */
public class PatientService {

    private final PatientDAO patientDAO = new PatientDAO();

    public List<Patient> getAllPatients() throws MedicareException {
        AuthorizationGuard.requireRoles(Role.ADMIN, Role.DOCTOR);
        return patientDAO.findAll();
    }

    public List<Patient> searchPatients(String keyword) throws MedicareException {
        AuthorizationGuard.requireRoles(Role.ADMIN, Role.DOCTOR);
        return patientDAO.search(keyword);
    }

    public Patient getPatientById(int patientId) throws MedicareException {
        AuthorizationGuard.requirePatientAccess(patientId);
        return patientDAO.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient record not found."));
    }

    public void updatePatientProfile(Patient patient) throws MedicareException {
        if (patient == null || patient.getPatientId() <= 0) {
            throw new ValidationException("Invalid patient record.");
        }
        AuthorizationGuard.requirePatientSelfOrAdmin(patient.getPatientId());

        patient.setFullName(InputValidator.requireNonBlank(patient.getFullName(), "Full Name"));
        patient.setDateOfBirth(InputValidator.validateDateOfBirth(patient.getDateOfBirth()));
        patient.setPhone(InputValidator.validatePhone(patient.getPhone()));
        patient.setEmail(InputValidator.validateEmail(patient.getEmail()));
        patient.setAddress(InputValidator.requireNonBlank(patient.getAddress(), "Address"));
        if (patient.getGender() == null || patient.getBloodGroup() == null) {
            throw new ValidationException("Gender and blood group are required.");
        }

        boolean updated = patientDAO.update(patient);
        if (!updated) {
            throw new ValidationException("Could not update patient profile.");
        }

        if (SessionContext.getCurrentUser() instanceof Patient loggedIn
                && loggedIn.getPatientId() == patient.getPatientId()) {
            SessionContext.login(patientDAO.findById(patient.getPatientId()).orElse(patient));
        }

        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "PATIENT_UPDATED", "PatientID=" + patient.getPatientId());
    }

    public void setPatientActive(int patientId, boolean active) throws MedicareException {
        AuthorizationGuard.requireRoles(Role.ADMIN);
        Patient p = patientDAO.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));
        p.setActive(active);
        patientDAO.update(p);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                active ? "PATIENT_ACTIVATED" : "PATIENT_DEACTIVATED", "PatientID=" + patientId);
    }
}

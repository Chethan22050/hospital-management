package com.medicare.security;

import com.medicare.exception.AuthenticationException;
import com.medicare.model.Doctor;
import com.medicare.model.Patient;
import com.medicare.model.User;
import com.medicare.model.enums.Role;
import java.util.Arrays;

/**
 * Enforces Role-Based Access Control (RBAC) and record-level ownership rules
 * so users cannot access or mutate unauthorized patient or clinical records.
 */
public final class AuthorizationGuard {

    private AuthorizationGuard() {
    }

    public static User requireAuthenticated() throws AuthenticationException {
        User user = SessionContext.getCurrentUser();
        if (user == null || !user.isActive()) {
            throw new AuthenticationException("Your session has expired or is not authenticated. Please log in.");
        }
        return user;
    }

    public static User requireRoles(Role... allowedRoles) throws AuthenticationException {
        User user = requireAuthenticated();
        boolean permitted = Arrays.stream(allowedRoles).anyMatch(r -> r == user.getRole());
        if (!permitted) {
            throw new AuthenticationException("Access denied for role: " + user.getRole().getDisplayName());
        }
        return user;
    }

    public static void requirePatientAccess(int targetPatientId) throws AuthenticationException {
        User user = requireAuthenticated();
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DOCTOR) {
            return;
        }
        if (user instanceof Patient patient && patient.getPatientId() == targetPatientId) {
            return;
        }
        throw new AuthenticationException("Unauthorized access: You cannot view or modify another patient's record.");
    }

    public static void requirePatientSelfOrAdmin(int targetPatientId) throws AuthenticationException {
        User user = requireAuthenticated();
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user instanceof Patient patient && patient.getPatientId() == targetPatientId) {
            return;
        }
        throw new AuthenticationException("Unauthorized access: Restricted to the owning patient or administrator.");
    }

    public static void requireDoctorSelfOrAdmin(int targetDoctorId) throws AuthenticationException {
        User user = requireAuthenticated();
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user instanceof Doctor doctor && doctor.getDoctorId() == targetDoctorId) {
            return;
        }
        throw new AuthenticationException("Unauthorized access: Restricted to the assigned doctor or administrator.");
    }

    public static void requireAppointmentAccess(int appointmentPatientId, int appointmentDoctorId)
            throws AuthenticationException {
        User user = requireAuthenticated();
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user instanceof Patient patient && patient.getPatientId() == appointmentPatientId) {
            return;
        }
        if (user instanceof Doctor doctor && doctor.getDoctorId() == appointmentDoctorId) {
            return;
        }
        throw new AuthenticationException("Unauthorized access: You are not a participant in this appointment.");
    }
}

package com.medicare.security;

import com.medicare.model.Doctor;
import com.medicare.model.Patient;
import com.medicare.model.User;
import com.medicare.model.enums.Role;

/**
 * Holds the currently authenticated user session in memory.
 */
public final class SessionContext {

    private static User currentUser;

    private SessionContext() {
    }

    public static synchronized void login(User user) {
        currentUser = user;
    }

    public static synchronized void logout() {
        currentUser = null;
    }

    public static synchronized User getCurrentUser() {
        return currentUser;
    }

    public static synchronized boolean isAuthenticated() {
        return currentUser != null && currentUser.isActive();
    }

    public static synchronized Role getCurrentRole() {
        return currentUser != null ? currentUser.getRole() : null;
    }

    public static synchronized int getCurrentPatientId() {
        if (currentUser instanceof Patient patient) {
            return patient.getPatientId();
        }
        return -1;
    }

    public static synchronized int getCurrentDoctorId() {
        if (currentUser instanceof Doctor doctor) {
            return doctor.getDoctorId();
        }
        return -1;
    }
}

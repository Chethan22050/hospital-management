package com.medicare;

import static org.junit.jupiter.api.Assertions.*;

import com.medicare.exception.AuthenticationException;
import com.medicare.model.Admin;
import com.medicare.model.Doctor;
import com.medicare.model.Patient;
import com.medicare.model.enums.Role;
import com.medicare.security.AuthorizationGuard;
import com.medicare.security.SessionContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AuthorizationGuardTest {

    @AfterEach
    void cleanupSession() {
        SessionContext.logout();
    }

    @Test
    void patientCannotAccessAnotherPatientsRecords() {
        Patient patient = new Patient();
        patient.setUserId(10);
        patient.setPatientId(5);
        patient.setUsername("arjun.rao");
        SessionContext.login(patient);

        assertDoesNotThrow(() -> AuthorizationGuard.requirePatientAccess(5));
        assertThrows(AuthenticationException.class, () -> AuthorizationGuard.requirePatientAccess(6));
        assertThrows(AuthenticationException.class, () -> AuthorizationGuard.requireRoles(Role.ADMIN));
    }

    @Test
    void doctorCanOnlyMutateOwnScheduleAndAppointments() {
        Doctor doctor = new Doctor();
        doctor.setUserId(20);
        doctor.setDoctorId(3);
        doctor.setUsername("dr.ananya");
        SessionContext.login(doctor);

        assertDoesNotThrow(() -> AuthorizationGuard.requireDoctorSelfOrAdmin(3));
        assertThrows(AuthenticationException.class, () -> AuthorizationGuard.requireDoctorSelfOrAdmin(4));
        assertDoesNotThrow(() -> AuthorizationGuard.requireAppointmentAccess(99, 3));
        assertThrows(AuthenticationException.class, () -> AuthorizationGuard.requireAppointmentAccess(99, 4));
    }

    @Test
    void adminHasSystemAccess() {
        Admin admin = new Admin(1, "admin", "admin@medicare.in", "hash", true, null, null);
        SessionContext.login(admin);

        assertDoesNotThrow(() -> AuthorizationGuard.requireRoles(Role.ADMIN));
        assertDoesNotThrow(() -> AuthorizationGuard.requirePatientAccess(999));
        assertDoesNotThrow(() -> AuthorizationGuard.requireDoctorSelfOrAdmin(999));
    }
}

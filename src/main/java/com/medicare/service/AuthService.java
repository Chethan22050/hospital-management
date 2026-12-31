package com.medicare.service;

import com.medicare.dao.DoctorDAO;
import com.medicare.dao.PatientDAO;
import com.medicare.dao.UserDAO;
import com.medicare.exception.AuthenticationException;
import com.medicare.exception.MedicareException;
import com.medicare.exception.ValidationException;
import com.medicare.model.Admin;
import com.medicare.model.Patient;
import com.medicare.model.User;
import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import com.medicare.model.enums.Role;
import com.medicare.security.PasswordHasher;
import com.medicare.security.SessionContext;
import com.medicare.util.AuditLogger;
import com.medicare.util.InputValidator;
import java.time.LocalDate;

/**
 * Handles secure authentication, role-specific hydration, and patient self-registration.
 */
public class AuthService {

    private final UserDAO userDAO = new UserDAO();
    private final PatientDAO patientDAO = new PatientDAO();
    private final DoctorDAO doctorDAO = new DoctorDAO();

    public User login(String identifier, String plainPassword) throws MedicareException {
        String cleanId = InputValidator.requireNonBlank(identifier, "Username or Email");
        InputValidator.requireNonBlank(plainPassword, "Password");

        User baseUser = userDAO.findByUsernameOrEmail(cleanId)
                .orElseThrow(() -> {
                    AuditLogger.log(cleanId, "LOGIN_FAILED", "Account not found");
                    return new AuthenticationException("Invalid username/email or password.");
                });

        if (!baseUser.isActive()) {
            AuditLogger.log(baseUser.getUsername(), "LOGIN_BLOCKED", "Account deactivated");
            throw new AuthenticationException("This account has been deactivated. Contact the administrator.");
        }

        if (!PasswordHasher.verify(plainPassword, baseUser.getPasswordHash())) {
            AuditLogger.log(baseUser.getUsername(), "LOGIN_FAILED", "Incorrect password");
            throw new AuthenticationException("Invalid username/email or password.");
        }

        userDAO.updateLastLogin(baseUser.getUserId());

        // Polymorphic hydration into the exact User subclass based on Role
        User hydratedUser = switch (baseUser.getRole()) {
            case PATIENT -> patientDAO.findByUserId(baseUser.getUserId())
                    .orElseThrow(() -> new AuthenticationException("Patient profile record missing."));
            case DOCTOR -> doctorDAO.findByUserId(baseUser.getUserId())
                    .orElseThrow(() -> new AuthenticationException("Doctor profile record missing."));
            case ADMIN -> new Admin(
                    baseUser.getUserId(),
                    baseUser.getUsername(),
                    baseUser.getEmail(),
                    baseUser.getPasswordHash(),
                    baseUser.isActive(),
                    baseUser.getLastLogin(),
                    baseUser.getCreatedAt()
            );
        };

        SessionContext.login(hydratedUser);
        AuditLogger.log(hydratedUser.getUsername(), "LOGIN_SUCCESS", "Role=" + hydratedUser.getRole());
        return hydratedUser;
    }

    public Patient registerPatient(String username, String email, String plainPassword,
                                   String fullName, LocalDate dob, Gender gender,
                                   BloodGroup bloodGroup, String phone, String address,
                                   String emergencyContact) throws MedicareException {
        String cleanUsername = InputValidator.validateUsername(username);
        String cleanEmail = InputValidator.validateEmail(email);
        InputValidator.validatePassword(plainPassword);
        String cleanName = InputValidator.requireNonBlank(fullName, "Full Name");
        LocalDate validDob = InputValidator.validateDateOfBirth(dob);
        if (gender == null) {
            throw new ValidationException("Gender is required.");
        }
        if (bloodGroup == null) {
            throw new ValidationException("Blood group is required.");
        }
        String cleanPhone = InputValidator.validatePhone(phone);
        String cleanAddress = InputValidator.requireNonBlank(address, "Address");
        String cleanEmergency = emergencyContact != null ? emergencyContact.trim() : "";

        if (userDAO.existsByUsernameOrEmail(cleanUsername, cleanEmail)) {
            throw new ValidationException("Username or Email is already registered.");
        }

        String hash = PasswordHasher.hash(plainPassword);
        Patient patient = new Patient(cleanUsername, cleanEmail, hash, cleanName,
                validDob, gender, bloodGroup, cleanPhone, cleanAddress, cleanEmergency);
        Patient saved = patientDAO.save(patient);
        AuditLogger.log(saved.getUsername(), "PATIENT_REGISTERED", "PatientID=" + saved.getPatientId());
        return saved;
    }

    public void changePassword(int userId, String currentPassword, String newPassword) throws MedicareException {
        User current = SessionContext.getCurrentUser();
        if (current == null || (current.getUserId() != userId && current.getRole() != Role.ADMIN)) {
            throw new AuthenticationException("Unauthorized password change attempt.");
        }
        InputValidator.validatePassword(newPassword);
        User dbUser = userDAO.findById(userId)
                .orElseThrow(() -> new AuthenticationException("User not found."));
        if (!PasswordHasher.verify(currentPassword, dbUser.getPasswordHash())) {
            throw new AuthenticationException("Current password is incorrect.");
        }
        userDAO.updatePassword(userId, PasswordHasher.hash(newPassword));
        AuditLogger.log(dbUser.getUsername(), "PASSWORD_CHANGED", "UserID=" + userId);
    }

    public void logout() {
        User user = SessionContext.getCurrentUser();
        if (user != null) {
            AuditLogger.log(user.getUsername(), "LOGOUT", "Session ended");
        }
        SessionContext.logout();
    }
}

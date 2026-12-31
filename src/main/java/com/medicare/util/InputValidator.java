package com.medicare.util;

import com.medicare.exception.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.regex.Pattern;

/**
 * Centralized input validation rules protecting forms, services, and persistence.
 */
public final class InputValidator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{4,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+91[-\\s]?)?[6-9]\\d{9}$");

    private InputValidator() {
    }

    public static String requireNonBlank(String value, String fieldName) throws ValidationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validateUsername(String username) throws ValidationException {
        String clean = requireNonBlank(username, "Username");
        if (!USERNAME_PATTERN.matcher(clean).matches()) {
            throw new ValidationException("Username must be 4-30 characters (letters, digits, ., _, -).");
        }
        return clean;
    }

    public static String validateEmail(String email) throws ValidationException {
        String clean = requireNonBlank(email, "Email");
        if (!EMAIL_PATTERN.matcher(clean).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return clean.toLowerCase();
    }

    public static String validatePhone(String phone) throws ValidationException {
        String clean = requireNonBlank(phone, "Phone number");
        if (!PHONE_PATTERN.matcher(clean).matches()) {
            throw new ValidationException("Phone must be a valid 10-digit Indian mobile number (starting 6-9).");
        }
        return clean;
    }

    public static void validatePassword(String password) throws ValidationException {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Password must contain at least one letter and one number.");
        }
    }

    public static LocalDate validateDateOfBirth(LocalDate dob) throws ValidationException {
        if (dob == null) {
            throw new ValidationException("Date of birth is required.");
        }
        if (dob.isAfter(LocalDate.now())) {
            throw new ValidationException("Date of birth cannot be in the future.");
        }
        if (dob.isBefore(LocalDate.now().minusYears(120))) {
            throw new ValidationException("Please enter a valid date of birth.");
        }
        return dob;
    }

    public static void validateFutureOrTodayDate(LocalDate date, String fieldName) throws ValidationException {
        if (date == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException(fieldName + " cannot be in the past.");
        }
    }

    public static BigDecimal validateNonNegativeMoney(BigDecimal amount, String fieldName) throws ValidationException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(fieldName + " must be zero or positive.");
        }
        return amount;
    }

    public static BigDecimal validatePositiveMoney(BigDecimal amount, String fieldName) throws ValidationException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return amount;
    }

    public static void validateTimeRange(LocalTime start, LocalTime end) throws ValidationException {
        if (start == null || end == null) {
            throw new ValidationException("Start time and end time are required.");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("End time must be after start time.");
        }
    }
}

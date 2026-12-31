package com.medicare;

import static org.junit.jupiter.api.Assertions.*;

import com.medicare.exception.ValidationException;
import com.medicare.util.InputValidator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class InputValidatorTest {

    @Test
    void validInputsShouldPass() throws ValidationException {
        assertEquals("patient@medicare.in", InputValidator.validateEmail("Patient@Medicare.in"));
        assertEquals("9845012345", InputValidator.validatePhone("9845012345"));
        assertEquals("arjun_rao", InputValidator.validateUsername("arjun_rao"));
        assertDoesNotThrow(() -> InputValidator.validatePassword("Pass123"));
        assertDoesNotThrow(() -> InputValidator.validateFutureOrTodayDate(LocalDate.now(), "Date"));
        assertDoesNotThrow(() -> InputValidator.validateTimeRange(LocalTime.of(9, 0), LocalTime.of(17, 0)));
    }

    @Test
    void invalidInputsShouldThrowValidationException() {
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail("bad-email"));
        assertThrows(ValidationException.class, () -> InputValidator.validatePhone("12345"));
        assertThrows(ValidationException.class, () -> InputValidator.validatePassword("abc"));
        assertThrows(ValidationException.class, () -> InputValidator.validatePassword("abcdefg"));
        assertThrows(ValidationException.class, () -> InputValidator.validateDateOfBirth(LocalDate.now().plusDays(1)));
        assertThrows(ValidationException.class, () -> InputValidator.validatePositiveMoney(BigDecimal.ZERO, "Amount"));
        assertThrows(ValidationException.class,
                () -> InputValidator.validateTimeRange(LocalTime.of(14, 0), LocalTime.of(10, 0)));
    }
}

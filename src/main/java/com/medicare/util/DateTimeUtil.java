package com.medicare.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatting utilities for dates, times, and Indian Rupee (INR) currency display.
 */
public final class DateTimeUtil {

    public static final DateTimeFormatter DATE_DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter TIME_DISPLAY = DateTimeFormatter.ofPattern("hh:mm a");
    public static final DateTimeFormatter DATETIME_DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private static final NumberFormat INR_FORMAT = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    private DateTimeUtil() {
    }

    public static String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_DISPLAY) : "-";
    }

    public static String formatTime(LocalTime time) {
        return time != null ? time.format(TIME_DISPLAY) : "-";
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATETIME_DISPLAY) : "-";
    }

    public static String formatCurrency(BigDecimal amount) {
        if (amount == null) {
            return INR_FORMAT.format(BigDecimal.ZERO);
        }
        return INR_FORMAT.format(amount);
    }
}

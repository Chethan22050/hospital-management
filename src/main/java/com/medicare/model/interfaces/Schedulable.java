package com.medicare.model.interfaces;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Contract for schedulable healthcare events such as appointments.
 */
public interface Schedulable {
    LocalDate getAppointmentDate();
    LocalTime getAppointmentTime();
    int getDoctorId();
    boolean isActiveBooking();
}

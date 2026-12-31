package com.medicare.model;

import com.medicare.model.interfaces.Identifiable;
import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Weekly schedule rule defining working hours and slot intervals for a doctor.
 */
public class DoctorAvailability implements Identifiable {

    private int availabilityId;
    private int doctorId;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private int slotDurationMins;
    private boolean active;

    public DoctorAvailability() {
        this.slotDurationMins = 30;
        this.active = true;
    }

    public DoctorAvailability(int doctorId, DayOfWeek dayOfWeek, LocalTime startTime,
                              LocalTime endTime, int slotDurationMins, boolean active) {
        this.doctorId = doctorId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotDurationMins = slotDurationMins;
        this.active = active;
    }

    @Override
    public int getId() {
        return availabilityId;
    }

    @Override
    public void setId(int id) {
        this.availabilityId = id;
    }

    public int getAvailabilityId() {
        return availabilityId;
    }

    public void setAvailabilityId(int availabilityId) {
        this.availabilityId = availabilityId;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public int getSlotDurationMins() {
        return slotDurationMins;
    }

    public void setSlotDurationMins(int slotDurationMins) {
        this.slotDurationMins = slotDurationMins;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

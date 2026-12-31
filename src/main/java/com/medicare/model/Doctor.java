package com.medicare.model;

import com.medicare.model.enums.Role;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Doctor domain model extending abstract User.
 */
public class Doctor extends User {

    private int doctorId;
    private String fullName;
    private String specialization;
    private String qualification;
    private int experienceYears;
    private String phone;
    private BigDecimal consultationFee;
    private String roomNumber;
    private boolean available;

    public Doctor() {
        super(Role.DOCTOR);
        this.available = true;
        this.consultationFee = BigDecimal.ZERO;
    }

    public Doctor(String username, String email, String passwordHash, String fullName,
                  String specialization, String qualification, int experienceYears,
                  String phone, BigDecimal consultationFee, String roomNumber, boolean available) {
        super(0, username, email, passwordHash, Role.DOCTOR, true, null, null);
        this.fullName = fullName;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experienceYears = Math.max(0, experienceYears);
        this.phone = phone;
        this.consultationFee = consultationFee != null ? consultationFee : BigDecimal.ZERO;
        this.roomNumber = roomNumber;
        this.available = available;
    }

    public Doctor(int userId, String username, String email, String passwordHash, boolean active,
                  LocalDateTime lastLogin, LocalDateTime createdAt,
                  int doctorId, String fullName, String specialization, String qualification,
                  int experienceYears, String phone, BigDecimal consultationFee,
                  String roomNumber, boolean available) {
        super(userId, username, email, passwordHash, Role.DOCTOR, active, lastLogin, createdAt);
        this.doctorId = doctorId;
        this.fullName = fullName;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experienceYears = experienceYears;
        this.phone = phone;
        this.consultationFee = consultationFee;
        this.roomNumber = roomNumber;
        this.available = available;
    }

    @Override
    public String getDisplayName() {
        return fullName != null ? fullName : getUsername();
    }

    @Override
    public String getDashboardSubtitle() {
        return "Doctor Workspace · " + (specialization != null ? specialization : "Medical Practice");
    }

    @Override
    public List<String> getAllowedModules() {
        return List.of("DASHBOARD", "DOCTOR_APPOINTMENTS", "DOCTOR_AVAILABILITY", "MEDICAL_RECORDS");
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        if (experienceYears < 0) {
            throw new IllegalArgumentException("Experience years cannot be negative.");
        }
        this.experienceYears = experienceYears;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        if (consultationFee != null && consultationFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Consultation fee cannot be negative.");
        }
        this.consultationFee = consultationFee != null ? consultationFee : BigDecimal.ZERO;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}

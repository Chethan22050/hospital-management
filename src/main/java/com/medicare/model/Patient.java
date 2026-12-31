package com.medicare.model;

import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import com.medicare.model.enums.Role;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;

/**
 * Patient domain model extending abstract User.
 */
public class Patient extends User {

    private int patientId;
    private String fullName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private BloodGroup bloodGroup;
    private String phone;
    private String address;
    private String emergencyContact;

    public Patient() {
        super(Role.PATIENT);
    }

    public Patient(String username, String email, String passwordHash, String fullName,
                   LocalDate dateOfBirth, Gender gender, BloodGroup bloodGroup,
                   String phone, String address, String emergencyContact) {
        super(0, username, email, passwordHash, Role.PATIENT, true, null, null);
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.bloodGroup = bloodGroup;
        this.phone = phone;
        this.address = address;
        this.emergencyContact = emergencyContact;
    }

    public Patient(int userId, String username, String email, String passwordHash, boolean active,
                   LocalDateTime lastLogin, LocalDateTime createdAt,
                   int patientId, String fullName, LocalDate dateOfBirth, Gender gender,
                   BloodGroup bloodGroup, String phone, String address, String emergencyContact) {
        super(userId, username, email, passwordHash, Role.PATIENT, active, lastLogin, createdAt);
        this.patientId = patientId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.bloodGroup = bloodGroup;
        this.phone = phone;
        this.address = address;
        this.emergencyContact = emergencyContact;
    }

    public int getAge() {
        if (dateOfBirth == null) {
            return 0;
        }
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    @Override
    public String getDisplayName() {
        return fullName != null ? fullName : getUsername();
    }

    @Override
    public String getDashboardSubtitle() {
        return "Patient Portal · Manage bookings, medical records & invoices";
    }

    @Override
    public List<String> getAllowedModules() {
        return List.of("DASHBOARD", "BOOK_APPOINTMENT", "MY_APPOINTMENTS", "MY_RECORDS", "MY_BILLING", "MY_PROFILE");
    }

    public int getPatientId() {
        return patientId;
    }

    public void setPatientId(int patientId) {
        this.patientId = patientId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public BloodGroup getBloodGroup() {
        return bloodGroup;
    }

    public void setBloodGroup(BloodGroup bloodGroup) {
        this.bloodGroup = bloodGroup;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }
}

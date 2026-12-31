package com.medicare.model.enums;

/**
 * Defines role-based access levels across MEDICARE.
 */
public enum Role {
    ADMIN("Administrator"),
    DOCTOR("Doctor"),
    PATIENT("Patient");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

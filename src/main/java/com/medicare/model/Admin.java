package com.medicare.model;

import com.medicare.model.enums.Role;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Administrator user extending abstract User with system-wide management access.
 */
public class Admin extends User {

    private String displayTitle;

    public Admin() {
        super(Role.ADMIN);
        this.displayTitle = "System Administrator";
    }

    public Admin(int userId, String username, String email, String passwordHash,
                 boolean active, LocalDateTime lastLogin, LocalDateTime createdAt) {
        super(userId, username, email, passwordHash, Role.ADMIN, active, lastLogin, createdAt);
        this.displayTitle = "System Admin";
    }

    @Override
    public String getDisplayName() {
        return displayTitle != null ? displayTitle : getUsername();
    }

    @Override
    public String getDashboardSubtitle() {
        return "Administration Console · Operations, Staff & Revenue Overview";
    }

    @Override
    public List<String> getAllowedModules() {
        return List.of("DASHBOARD", "MANAGE_DOCTORS", "MANAGE_PATIENTS",
                "MANAGE_APPOINTMENTS", "BILLING", "MEDICAL_RECORDS");
    }

    public void setDisplayTitle(String displayTitle) {
        this.displayTitle = displayTitle;
    }
}

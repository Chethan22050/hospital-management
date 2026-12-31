package com.medicare.model;

import com.medicare.model.enums.Role;
import com.medicare.model.interfaces.Authenticatable;
import com.medicare.model.interfaces.Identifiable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Abstract base class representing any authenticated MEDICARE account.
 * Demonstrates Abstraction, Encapsulation, Inheritance, and Polymorphism.
 */
public abstract class User implements Authenticatable, Identifiable {

    private int userId;
    private String username;
    private String email;
    private String passwordHash;
    private Role role;
    private boolean active;
    private LocalDateTime lastLogin;
    private LocalDateTime createdAt;

    protected User() {
        this.active = true;
    }

    protected User(Role role) {
        this();
        this.role = role;
    }

    protected User(int userId, String username, String email, String passwordHash,
                   Role role, boolean active, LocalDateTime lastLogin, LocalDateTime createdAt) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = active;
        this.lastLogin = lastLogin;
        this.createdAt = createdAt;
    }

    // Polymorphic role contract implemented differently by Patient, Doctor, and Admin
    public abstract String getDisplayName();
    public abstract String getDashboardSubtitle();
    public abstract List<String> getAllowedModules();

    @Override
    public int getId() {
        return userId;
    }

    @Override
    public void setId(int id) {
        this.userId = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    @Override
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    @Override
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    @Override
    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getLastLogin() {
        return lastLogin;
    }

    public void setLastLogin(LocalDateTime lastLogin) {
        this.lastLogin = lastLogin;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return userId == user.userId && Objects.equals(username, user.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, username);
    }

    @Override
    public String toString() {
        return getDisplayName() + " (" + role + ")";
    }
}

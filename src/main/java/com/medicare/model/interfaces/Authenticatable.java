package com.medicare.model.interfaces;

import com.medicare.model.enums.Role;

/**
 * Authentication and authorization contract for system accounts.
 */
public interface Authenticatable {
    String getUsername();
    String getEmail();
    String getPasswordHash();
    Role getRole();
    boolean isActive();
}

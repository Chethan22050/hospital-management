package com.medicare.model.interfaces;

/**
 * Common identity contract implemented by all persistent entities.
 */
public interface Identifiable {
    int getId();
    void setId(int id);
}

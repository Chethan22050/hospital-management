package com.medicare.ui.components;

/**
 * Interface implemented by all workspace panels so navigation switches reload fresh DB data.
 */
public interface RefreshableView {
    void refreshData();
}

package com.medicare;

import com.formdev.flatlaf.FlatLightLaf;
import com.medicare.config.DatabaseConnection;
import com.medicare.ui.auth.LoginFrame;
import com.medicare.ui.theme.ThemePalette;
import java.awt.Color;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for MEDICARE - Smart Healthcare Management System.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        configureModernTheme();

        SwingUtilities.invokeLater(() -> {
            if (!DatabaseConnection.testConnection()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Could not connect to MySQL database (`medicare_db`).\n"
                                + "Please ensure MySQL is running on localhost:3306 and run database/01_schema.sql.\n"
                                + "You may still open the Login screen to check connection settings.",
                        "MEDICARE - Database Connection Warning",
                        JOptionPane.WARNING_MESSAGE
                );
            }
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }

    public static void configureModernTheme() {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", ThemePalette.PRIMARY_BLUE);
        UIManager.put("Table.selectionBackground", ThemePalette.ROW_SELECT);
        UIManager.put("Table.selectionForeground", ThemePalette.TEXT_PRIMARY);
        UIManager.put("Panel.background", ThemePalette.CANVAS_BG);
        UIManager.put("OptionPane.background", Color.WHITE);
    }
}

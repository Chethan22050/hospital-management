package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Factory helpers for consistent Healthcare SaaS buttons, inputs, and dialogs.
 */
public final class UIHelper {

    private UIHelper() {
    }

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UIFonts.BODY_BOLD);
        btn.setBackground(ThemePalette.PRIMARY_BLUE);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        btn.putClientProperty("JButton.buttonType", "roundRect");
        return btn;
    }

    public static JButton tealButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UIFonts.BODY_BOLD);
        btn.setBackground(ThemePalette.TEAL_ACCENT);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        btn.putClientProperty("JButton.buttonType", "roundRect");
        return btn;
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UIFonts.BODY_BOLD);
        btn.setBackground(ThemePalette.SURFACE_TINT);
        btn.setForeground(ThemePalette.PRIMARY_BLUE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_LIGHT, 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UIFonts.BODY_BOLD);
        btn.setBackground(ThemePalette.DANGER_BG);
        btn.setForeground(ThemePalette.DANGER_TEXT);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        return btn;
    }

    public static JTextField styledTextField(String placeholder) {
        JTextField tf = new JTextField();
        tf.setFont(UIFonts.BODY);
        tf.setPreferredSize(new Dimension(240, 36));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tf.putClientProperty("JTextField.placeholderText", placeholder);
        tf.putClientProperty("JComponent.roundRect", true);
        return tf;
    }

    public static JPasswordField styledPasswordField(String placeholder) {
        JPasswordField pf = new JPasswordField();
        pf.setFont(UIFonts.BODY);
        pf.setPreferredSize(new Dimension(240, 36));
        pf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        pf.putClientProperty("JTextField.placeholderText", placeholder);
        pf.putClientProperty("JComponent.roundRect", true);
        return pf;
    }

    public static <T> JComboBox<T> styledComboBox(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(UIFonts.BODY);
        box.setPreferredSize(new Dimension(200, 36));
        return box;
    }

    public static JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIFonts.SMALL_BOLD);
        lbl.setForeground(ThemePalette.TEXT_SECONDARY);
        return lbl;
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "MEDICARE - Notice", JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "MEDICARE - Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirmAction(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "MEDICARE - Confirmation",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}

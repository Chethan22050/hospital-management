package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * Rounded status pill badge used in headers and table cells.
 */
public class StatusBadge extends JLabel {

    private Color pillBg = ThemePalette.INFO_BG;

    public StatusBadge(String text) {
        super(text, SwingConstants.CENTER);
        setOpaque(false);
        setFont(UIFonts.BADGE);
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        applyStatusStyle(text);
    }

    public final void applyStatusStyle(String statusText) {
        String key = statusText == null ? "" : statusText.trim().toUpperCase();
        switch (key) {
            case "CONFIRMED", "COMPLETED", "PAID", "ACTIVE", "AVAILABLE" -> {
                pillBg = ThemePalette.TEAL_SOFT;
                setForeground(ThemePalette.TEAL_TEXT);
            }
            case "PENDING", "PARTIAL" -> {
                pillBg = ThemePalette.WARNING_BG;
                setForeground(ThemePalette.WARNING_TEXT);
            }
            case "CANCELLED", "UNPAID", "INACTIVE", "UNAVAILABLE", "REFUNDED" -> {
                pillBg = ThemePalette.DANGER_BG;
                setForeground(ThemePalette.DANGER_TEXT);
            }
            default -> {
                pillBg = ThemePalette.INFO_BG;
                setForeground(ThemePalette.INFO_TEXT);
            }
        }
        setText(statusText != null ? statusText.toUpperCase() : "-");
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width + 8, 86), Math.max(d.height, 24));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(pillBg);
        g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 18, 18);
        g2.dispose();
        super.paintComponent(g);
    }
}

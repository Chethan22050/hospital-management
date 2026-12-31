package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Clean SaaS KPI metric card displaying a crisp Java2D vector icon chip,
 * metric label, bold value, and concise caption.
 */
public class StatCard extends RoundedPanel {

    private final JLabel valueLabel;
    private final JLabel captionLabel;

    public StatCard(String title, String initialValue, String caption, String iconType, Color accentBg, Color accentFg) {
        super(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        setLayout(new BorderLayout(8, 4));
        setBorder(BorderFactory.createEmptyBorder(15, 16, 15, 16));

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UIFonts.SMALL_BOLD);
        titleLbl.setForeground(ThemePalette.TEXT_MUTED);

        valueLabel = new JLabel(initialValue);
        valueLabel.setFont(UIFonts.KPI_VALUE);
        valueLabel.setForeground(ThemePalette.TEXT_PRIMARY);

        captionLabel = new JLabel(caption);
        captionLabel.setFont(UIFonts.SMALL);
        captionLabel.setForeground(ThemePalette.TEXT_SECONDARY);

        textCol.add(titleLbl);
        textCol.add(Box.createVerticalStrut(5));
        textCol.add(valueLabel);
        textCol.add(Box.createVerticalStrut(3));
        textCol.add(captionLabel);

        JPanel iconBadge = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accentBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                paintVectorIcon(g2, iconType, accentFg, getWidth(), getHeight());
                g2.dispose();
            }
        };
        iconBadge.setOpaque(false);
        iconBadge.setPreferredSize(new Dimension(40, 40));

        JPanel iconWrap = new JPanel(new BorderLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(iconBadge, BorderLayout.NORTH);

        add(textCol, BorderLayout.CENTER);
        add(iconWrap, BorderLayout.EAST);
    }

    private static void paintVectorIcon(Graphics2D g2, String type, Color fg, int w, int h) {
        g2.setColor(fg);
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int cx = w / 2;
        int cy = h / 2;
        switch (type) {
            case "USERS", "○" -> {
                g2.drawOval(cx - 5, cy - 8, 10, 10);
                g2.drawArc(cx - 9, cy + 2, 18, 10, 0, 180);
            }
            case "DOCTOR", "+" -> {
                g2.fillRoundRect(cx - 2, cy - 8, 4, 16, 2, 2);
                g2.fillRoundRect(cx - 8, cy - 2, 16, 4, 2, 2);
            }
            case "CLOCK", "◷" -> {
                g2.drawOval(cx - 8, cy - 8, 16, 16);
                g2.drawLine(cx, cy - 4, cx, cy);
                g2.drawLine(cx, cy, cx + 4, cy + 2);
            }
            case "CHECK", "✓" -> {
                g2.drawOval(cx - 8, cy - 8, 16, 16);
                g2.drawLine(cx - 4, cy, cx - 1, cy + 3);
                g2.drawLine(cx - 1, cy + 3, cx + 5, cy - 3);
            }
            case "MONEY", "₹" -> {
                g2.setFont(UIFonts.CARD_TITLE);
                g2.drawString("₹", cx - 4, cy + 5);
            }
            default -> {
                // Calendar / list icon
                g2.drawRoundRect(cx - 8, cy - 7, 16, 14, 3, 3);
                g2.drawLine(cx - 8, cy - 2, cx + 8, cy - 2);
                g2.drawLine(cx - 4, cy - 9, cx - 4, cy - 5);
                g2.drawLine(cx + 4, cy - 9, cx + 4, cy - 5);
            }
        }
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setCaption(String caption) {
        captionLabel.setText(caption);
    }
}

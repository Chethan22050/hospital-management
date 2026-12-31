package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/**
 * Modern rounded sidebar navigation button with active indicator pill and crisp Java2D vector icon.
 */
public class SidebarButton extends JButton {

    private final String iconKey;
    private final String labelText;
    private boolean selectedState = false;
    private boolean hovered = false;

    public SidebarButton(String label, String iconGlyph) {
        super(label);
        this.labelText = label;
        this.iconKey = iconGlyph;
        setFont(UIFonts.BODY_BOLD);
        setHorizontalAlignment(SwingConstants.LEFT);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 40, 10, 14));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setPreferredSize(new Dimension(224, 42));
        setForeground(ThemePalette.TEXT_SECONDARY);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    public String getLabelText() {
        return labelText;
    }

    public void setSelectedState(boolean selected) {
        this.selectedState = selected;
        setForeground(selected ? ThemePalette.PRIMARY_BLUE : ThemePalette.TEXT_SECONDARY);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (selectedState) {
            g2.setColor(ThemePalette.SURFACE_TINT);
            g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 10, 10);
            g2.setColor(ThemePalette.PRIMARY_BLUE);
            g2.fillRoundRect(4, 8, 4, getHeight() - 16, 4, 4);
        } else if (hovered) {
            g2.setColor(new Color(241, 245, 249));
            g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 10, 10);
        }

        Color iconColor = selectedState ? ThemePalette.PRIMARY_BLUE : ThemePalette.TEXT_MUTED;
        paintNavIcon(g2, iconKey, iconColor, 24, getHeight() / 2);

        g2.dispose();
        super.paintComponent(g);
    }

    private static void paintNavIcon(Graphics2D g2, String key, Color color, int cx, int cy) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (key) {
            case "■" -> {
                g2.drawRoundRect(cx - 6, cy - 6, 5, 5, 1, 1);
                g2.drawRoundRect(cx + 1, cy - 6, 5, 5, 1, 1);
                g2.drawRoundRect(cx - 6, cy + 1, 5, 5, 1, 1);
                g2.drawRoundRect(cx + 1, cy + 1, 5, 5, 1, 1);
            }
            case "+" -> {
                g2.drawOval(cx - 7, cy - 7, 14, 14);
                g2.drawLine(cx, cy - 4, cx, cy + 4);
                g2.drawLine(cx - 4, cy, cx + 4, cy);
            }
            case "○" -> {
                g2.drawOval(cx - 4, cy - 6, 8, 7);
                g2.drawArc(cx - 7, cy + 2, 14, 8, 0, 180);
            }
            case "◷" -> {
                g2.drawOval(cx - 7, cy - 7, 14, 14);
                g2.drawLine(cx, cy - 4, cx, cy);
                g2.drawLine(cx, cy, cx + 3, cy + 2);
            }
            case "₹" -> {
                g2.setFont(UIFonts.BODY_BOLD);
                g2.drawString("₹", cx - 4, cy + 5);
            }
            default -> {
                g2.drawRoundRect(cx - 7, cy - 6, 14, 12, 3, 3);
                g2.drawLine(cx - 7, cy - 2, cx + 7, cy - 2);
            }
        }
    }
}

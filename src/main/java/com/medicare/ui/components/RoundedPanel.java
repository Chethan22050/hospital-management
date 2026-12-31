package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * Custom anti-aliased rounded container with hairline border for modern card layouts.
 * Demonstrates Method Overriding (paintComponent) and Java2D rendering.
 */
public class RoundedPanel extends JPanel {

    private int cornerRadius;
    private Color borderColor;
    private Color fillColor;

    public RoundedPanel() {
        this(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
    }

    public RoundedPanel(LayoutManager layout) {
        this(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        setLayout(layout);
    }

    public RoundedPanel(int cornerRadius, Color fillColor, Color borderColor) {
        this.cornerRadius = cornerRadius;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        setOpaque(false);
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setColor(fillColor);
        g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}

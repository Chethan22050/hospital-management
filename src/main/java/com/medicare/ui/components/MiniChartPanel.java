package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;

/**
 * Custom Java2D horizontal bar chart panel displaying appointment statistics cleanly.
 */
public class MiniChartPanel extends RoundedPanel {

    private final String title;
    private Map<String, Integer> data = new LinkedHashMap<>();

    public MiniChartPanel(String title) {
        super(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        this.title = title;
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setPreferredSize(new Dimension(380, 240));
    }

    public void setData(Map<String, Integer> data) {
        this.data = data != null ? new LinkedHashMap<>(data) : new LinkedHashMap<>();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(UIFonts.CARD_TITLE);
        g2.setColor(ThemePalette.TEXT_PRIMARY);
        g2.drawString(title, 18, 30);

        if (data.isEmpty()) {
            g2.setFont(UIFonts.BODY);
            g2.setColor(ThemePalette.TEXT_MUTED);
            g2.drawString("No appointment statistics available yet.", 18, 70);
            g2.dispose();
            return;
        }

        int maxVal = 1;
        for (Integer v : data.values()) {
            if (v != null && v > maxVal) {
                maxVal = v;
            }
        }

        Color[] barPalette = {
            ThemePalette.PRIMARY_BLUE,
            ThemePalette.TEAL_ACCENT,
            new Color(59, 130, 246),
            new Color(20, 184, 166),
            new Color(99, 102, 241)
        };

        int y = 58;
        int labelWidth = 140;
        int barMaxWidth = Math.max(80, getWidth() - labelWidth - 80);
        int idx = 0;

        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            if (y > getHeight() - 24) {
                break;
            }
            int count = entry.getValue() != null ? entry.getValue() : 0;
            String label = entry.getKey();
            if (label.length() > 18) {
                label = label.substring(0, 16) + "..";
            }

            g2.setFont(UIFonts.SMALL_BOLD);
            g2.setColor(ThemePalette.TEXT_SECONDARY);
            g2.drawString(label, 18, y + 13);

            int trackX = 18 + labelWidth;
            g2.setColor(ThemePalette.ROW_ALT);
            g2.fillRoundRect(trackX, y, barMaxWidth, 16, 10, 10);

            int fillW = count == 0 ? 0 : Math.max(12, (int) ((count / (double) maxVal) * barMaxWidth));
            if (fillW > 0) {
                g2.setColor(barPalette[idx % barPalette.length]);
                g2.fillRoundRect(trackX, y, fillW, 16, 10, 10);
            }

            g2.setColor(ThemePalette.TEXT_PRIMARY);
            g2.drawString(String.valueOf(count), trackX + barMaxWidth + 10, y + 13);

            y += 32;
            idx++;
        }
        g2.dispose();
    }
}

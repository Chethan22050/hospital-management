package com.medicare.ui.theme;

import java.awt.Color;

/**
 * Restrained clinical Healthcare SaaS color palette:
 * Crisp whites, soft ice-blue canvas, medical blue primary, and healing teal secondary accents.
 */
public final class ThemePalette {

    public static final Color CANVAS_BG = new Color(244, 248, 252);       // #F4F8FC
    public static final Color SURFACE_WHITE = Color.WHITE;                // #FFFFFF
    public static final Color SURFACE_TINT = new Color(239, 246, 255);    // #EFF6FF
    public static final Color BORDER_LIGHT = new Color(226, 232, 240);    // #E2E8F0

    public static final Color PRIMARY_BLUE = new Color(21, 101, 192);     // #1565C0
    public static final Color PRIMARY_BLUE_HOVER = new Color(13, 71, 161);// #0D47A1
    public static final Color PRIMARY_BLUE_SOFT = new Color(219, 234, 254);// #DBEAFE

    public static final Color TEAL_ACCENT = new Color(13, 148, 136);      // #0D9488
    public static final Color TEAL_SOFT = new Color(204, 251, 241);       // #CCFBF1
    public static final Color TEAL_TEXT = new Color(15, 118, 110);        // #0F766E

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);       // #0F172A
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);    // #475569
    public static final Color TEXT_MUTED = new Color(100, 116, 139);      // #64748B

    public static final Color WARNING_BG = new Color(254, 243, 199);      // #FEF3C7
    public static final Color WARNING_TEXT = new Color(180, 83, 9);       // #B45309

    public static final Color DANGER_BG = new Color(254, 226, 226);       // #FEE2E2
    public static final Color DANGER_TEXT = new Color(185, 28, 28);       // #B91C1C

    public static final Color INFO_BG = new Color(224, 242, 254);         // #E0F2FE
    public static final Color INFO_TEXT = new Color(3, 105, 161);         // #0369A1

    public static final Color ROW_ALT = new Color(248, 250, 252);         // #F8FAFC
    public static final Color ROW_SELECT = new Color(224, 242, 254);      // #E0F2FE

    private ThemePalette() {
    }
}

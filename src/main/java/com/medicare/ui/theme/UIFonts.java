package com.medicare.ui.theme;

import java.awt.Font;

/**
 * Consistent typographic hierarchy using Segoe UI across the desktop interface.
 */
public final class UIFonts {

    private static final String FAMILY = "Segoe UI";

    public static final Font HERO_TITLE = new Font(FAMILY, Font.BOLD, 28);
    public static final Font PAGE_TITLE = new Font(FAMILY, Font.BOLD, 22);
    public static final Font KPI_VALUE = new Font(FAMILY, Font.BOLD, 26);
    public static final Font CARD_TITLE = new Font(FAMILY, Font.BOLD, 15);
    public static final Font SUBTITLE = new Font(FAMILY, Font.PLAIN, 13);
    public static final Font BODY = new Font(FAMILY, Font.PLAIN, 13);
    public static final Font BODY_BOLD = new Font(FAMILY, Font.BOLD, 13);
    public static final Font SMALL = new Font(FAMILY, Font.PLAIN, 12);
    public static final Font SMALL_BOLD = new Font(FAMILY, Font.BOLD, 12);
    public static final Font BADGE = new Font(FAMILY, Font.BOLD, 11);

    private UIFonts() {
    }
}

package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Interactive monthly Appointment Calendar component.
 * Highlights today's date, available working days, and fires callbacks on date selection.
 */
public class CalendarPanel extends RoundedPanel {

    private YearMonth displayedMonth;
    private LocalDate selectedDate;
    private Set<DayOfWeek> highlightedWorkingDays = new HashSet<>();
    private final JLabel monthTitleLabel;
    private final JPanel gridPanel;
    private Consumer<LocalDate> onDateSelected;

    public CalendarPanel() {
        super(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        this.displayedMonth = YearMonth.now();
        this.selectedDate = LocalDate.now();

        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JButton prevBtn = navButton("<");
        JButton nextBtn = navButton(">");
        monthTitleLabel = new JLabel("", SwingConstants.CENTER);
        monthTitleLabel.setFont(UIFonts.CARD_TITLE);
        monthTitleLabel.setForeground(ThemePalette.TEXT_PRIMARY);

        prevBtn.addActionListener(e -> {
            displayedMonth = displayedMonth.minusMonths(1);
            renderCalendar();
        });
        nextBtn.addActionListener(e -> {
            displayedMonth = displayedMonth.plusMonths(1);
            renderCalendar();
        });

        header.add(prevBtn, BorderLayout.WEST);
        header.add(monthTitleLabel, BorderLayout.CENTER);
        header.add(nextBtn, BorderLayout.EAST);

        gridPanel = new JPanel(new GridLayout(0, 7, 4, 4));
        gridPanel.setOpaque(false);

        add(header, BorderLayout.NORTH);
        add(gridPanel, BorderLayout.CENTER);
        renderCalendar();
    }

    private JButton navButton(String label) {
        JButton btn = new JButton(label);
        btn.setFont(UIFonts.BODY_BOLD);
        btn.setPreferredSize(new Dimension(34, 28));
        btn.setFocusPainted(false);
        btn.setBackground(ThemePalette.SURFACE_TINT);
        btn.setForeground(ThemePalette.PRIMARY_BLUE);
        btn.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public void setOnDateSelected(Consumer<LocalDate> onDateSelected) {
        this.onDateSelected = onDateSelected;
    }

    public void setHighlightedWorkingDays(Set<DayOfWeek> days) {
        this.highlightedWorkingDays = days != null ? new HashSet<>(days) : new HashSet<>();
        renderCalendar();
    }

    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    public void setSelectedDate(LocalDate date) {
        if (date != null) {
            this.selectedDate = date;
            this.displayedMonth = YearMonth.from(date);
            renderCalendar();
        }
    }

    private void renderCalendar() {
        String monthText = displayedMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + displayedMonth.getYear();
        monthTitleLabel.setText(monthText);

        gridPanel.removeAll();
        String[] dayHeaders = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (String h : dayHeaders) {
            JLabel lbl = new JLabel(h, SwingConstants.CENTER);
            lbl.setFont(UIFonts.SMALL_BOLD);
            lbl.setForeground(ThemePalette.TEXT_MUTED);
            gridPanel.add(lbl);
        }

        LocalDate firstOfMonth = displayedMonth.atDay(1);
        int leadingBlanks = firstOfMonth.getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leadingBlanks; i++) {
            gridPanel.add(new JLabel(""));
        }

        LocalDate today = LocalDate.now();
        int daysInMonth = displayedMonth.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = displayedMonth.atDay(day);
            JButton dayBtn = new JButton(String.valueOf(day));
            dayBtn.setFont(UIFonts.SMALL_BOLD);
            dayBtn.setFocusPainted(false);
            dayBtn.setPreferredSize(new Dimension(36, 32));
            dayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            boolean isPast = date.isBefore(today);
            boolean isSelected = date.equals(selectedDate);
            boolean isWorkingDay = highlightedWorkingDays.isEmpty()
                    || highlightedWorkingDays.contains(date.getDayOfWeek());

            if (isSelected) {
                dayBtn.setBackground(ThemePalette.PRIMARY_BLUE);
                dayBtn.setForeground(Color.WHITE);
                dayBtn.setBorder(BorderFactory.createLineBorder(ThemePalette.PRIMARY_BLUE_HOVER, 1));
            } else if (isPast) {
                dayBtn.setEnabled(false);
                dayBtn.setBackground(ThemePalette.ROW_ALT);
                dayBtn.setForeground(ThemePalette.TEXT_MUTED);
                dayBtn.setBorder(BorderFactory.createEmptyBorder());
            } else if (isWorkingDay) {
                dayBtn.setBackground(date.equals(today) ? ThemePalette.TEAL_SOFT : ThemePalette.SURFACE_TINT);
                dayBtn.setForeground(date.equals(today) ? ThemePalette.TEAL_TEXT : ThemePalette.PRIMARY_BLUE);
                dayBtn.setBorder(BorderFactory.createLineBorder(
                        date.equals(today) ? ThemePalette.TEAL_ACCENT : ThemePalette.BORDER_LIGHT, 1));
            } else {
                dayBtn.setBackground(ThemePalette.SURFACE_WHITE);
                dayBtn.setForeground(ThemePalette.TEXT_MUTED);
                dayBtn.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_LIGHT, 1));
            }

            if (!isPast) {
                dayBtn.addActionListener(e -> {
                    selectedDate = date;
                    renderCalendar();
                    if (onDateSelected != null) {
                        onDateSelected.accept(date);
                    }
                });
            }
            gridPanel.add(dayBtn);
        }

        gridPanel.revalidate();
        gridPanel.repaint();
    }
}

package com.medicare.ui.components;

import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Styled Swing JTable wrapper with alternating rows, clean header, and status pill renderer.
 */
public class ModernTable extends JTable {

    public ModernTable(DefaultTableModel model) {
        super(model);
        setFont(UIFonts.BODY);
        setForeground(ThemePalette.TEXT_PRIMARY);
        setBackground(ThemePalette.SURFACE_WHITE);
        setRowHeight(38);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(ThemePalette.BORDER_LIGHT);
        setIntercellSpacing(new Dimension(0, 1));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setAutoCreateRowSorter(true);

        JTableHeader header = getTableHeader();
        header.setFont(UIFonts.SMALL_BOLD);
        header.setBackground(ThemePalette.ROW_ALT);
        header.setForeground(ThemePalette.TEXT_SECONDARY);
        header.setPreferredSize(new Dimension(header.getWidth(), 38));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER_LIGHT));

        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                if (isSelected) {
                    c.setBackground(ThemePalette.ROW_SELECT);
                    c.setForeground(ThemePalette.TEXT_PRIMARY);
                } else {
                    c.setBackground(row % 2 == 0 ? ThemePalette.SURFACE_WHITE : ThemePalette.ROW_ALT);
                    c.setForeground(ThemePalette.TEXT_PRIMARY);
                }
                return c;
            }
        });
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    public void attachStatusBadgeRenderer(int columnIndex) {
        getColumnModel().getColumn(columnIndex).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JPanel cell = new JPanel(new BorderLayout());
                cell.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
                cell.setBackground(isSelected
                        ? ThemePalette.ROW_SELECT
                        : (row % 2 == 0 ? ThemePalette.SURFACE_WHITE : ThemePalette.ROW_ALT));
                StatusBadge badge = new StatusBadge(value != null ? value.toString() : "-");
                badge.setHorizontalAlignment(SwingConstants.CENTER);
                cell.add(badge, BorderLayout.CENTER);
                return cell;
            }
        });
    }

    public static JScrollPane wrapInScrollPane(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_LIGHT, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }
}

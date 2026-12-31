package com.medicare.ui.doctor;

import com.medicare.exception.MedicareException;
import com.medicare.model.Doctor;
import com.medicare.model.DoctorAvailability;
import com.medicare.security.SessionContext;
import com.medicare.service.DoctorService;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import com.medicare.util.DateTimeUtil;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Allows a Doctor to configure weekly consulting hours, slot intervals, and active days.
 */
public class DoctorAvailabilityPanel extends JPanel implements RefreshableView {

    private final DoctorService doctorService = new DoctorService();
    private final DefaultTableModel scheduleModel;
    private final ModernTable scheduleTable;

    private final JComboBox<DayOfWeek> dayBox = UIHelper.styledComboBox(DayOfWeek.values());
    private final JTextField startField = UIHelper.styledTextField("HH:mm (e.g. 09:30)");
    private final JTextField endField = UIHelper.styledTextField("HH:mm (e.g. 17:00)");
    private final JComboBox<Integer> durationBox = UIHelper.styledComboBox(new Integer[]{15, 20, 30, 45, 60});
    private final JCheckBox activeCheck = new JCheckBox("Day Active for Booking");

    public DoctorAvailabilityPanel() {
        setLayout(new GridLayout(1, 2, 18, 0));
        setBackground(ThemePalette.CANVAS_BG);

        // Left: Current Weekly Schedule Table
        RoundedPanel tableCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("My Weekly Consultation Schedule");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        String[] cols = {"Day", "Start Time", "End Time", "Slot (mins)", "Status"};
        scheduleModel = new DefaultTableModel(cols, 0);
        scheduleTable = new ModernTable(scheduleModel);
        scheduleTable.attachStatusBadgeRenderer(4);
        scheduleTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && scheduleTable.getSelectedRow() >= 0) {
                int r = scheduleTable.convertRowIndexToModel(scheduleTable.getSelectedRow());
                dayBox.setSelectedItem(DayOfWeek.valueOf(scheduleModel.getValueAt(r, 0).toString()));
            }
        });

        tableCard.add(title, BorderLayout.NORTH);
        tableCard.add(ModernTable.wrapInScrollPane(scheduleTable), BorderLayout.CENTER);

        // Right: Schedule Editor Form
        RoundedPanel editorCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        editorCard.setLayout(new BorderLayout(0, 14));
        editorCard.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel editTitle = new JLabel("Configure Day Availability");
        editTitle.setFont(UIFonts.CARD_TITLE);
        editTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 6, 7, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        startField.setText("09:30");
        endField.setText("17:00");
        durationBox.setSelectedItem(30);
        activeCheck.setSelected(true);
        activeCheck.setFont(UIFonts.BODY_BOLD);
        activeCheck.setOpaque(false);

        int row = 0;
        addRow(form, gbc, row++, "Day of Week", dayBox);
        addRow(form, gbc, row++, "Start Time (24h HH:mm)", startField);
        addRow(form, gbc, row++, "End Time (24h HH:mm)", endField);
        addRow(form, gbc, row++, "Slot Duration (minutes)", durationBox);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        form.add(activeCheck, gbc);

        JButton saveBtn = UIHelper.tealButton("Save Schedule Rule");
        saveBtn.addActionListener(e -> saveSchedule());

        editorCard.add(editTitle, BorderLayout.NORTH);
        editorCard.add(form, BorderLayout.CENTER);
        editorCard.add(saveBtn, BorderLayout.SOUTH);

        add(tableCard);
        add(editorCard);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridwidth = 1;
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.4;
        panel.add(UIHelper.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.6;
        panel.add(comp, gbc);
    }

    @Override
    public void refreshData() {
        if (!(SessionContext.getCurrentUser() instanceof Doctor doc)) {
            return;
        }
        new SwingWorker<List<DoctorAvailability>, Void>() {
            @Override
            protected List<DoctorAvailability> doInBackground() throws Exception {
                return doctorService.getDoctorAvailability(doc.getDoctorId());
            }

            @Override
            protected void done() {
                try {
                    scheduleModel.setRowCount(0);
                    for (DoctorAvailability da : get()) {
                        scheduleModel.addRow(new Object[]{
                                da.getDayOfWeek().name(),
                                DateTimeUtil.formatTime(da.getStartTime()),
                                DateTimeUtil.formatTime(da.getEndTime()),
                                da.getSlotDurationMins() + " min",
                                da.isActive() ? "ACTIVE" : "INACTIVE"
                        });
                    }
                } catch (Exception ex) {
                    UIHelper.showError(DoctorAvailabilityPanel.this, "Unable to load schedule: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void saveSchedule() {
        if (!(SessionContext.getCurrentUser() instanceof Doctor doc)) {
            return;
        }
        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(startField.getText().trim());
            end = LocalTime.parse(endField.getText().trim());
        } catch (DateTimeParseException ex) {
            UIHelper.showError(this, "Enter start and end times in 24-hour HH:mm format (e.g., 09:30, 17:00).");
            return;
        }

        DoctorAvailability avail = new DoctorAvailability(
                doc.getDoctorId(),
                (DayOfWeek) dayBox.getSelectedItem(),
                start,
                end,
                (Integer) durationBox.getSelectedItem(),
                activeCheck.isSelected()
        );

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                doctorService.saveAvailability(avail);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UIHelper.showSuccess(DoctorAvailabilityPanel.this,
                            "Availability saved for " + avail.getDayOfWeek() + ".");
                    refreshData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UIHelper.showError(DoctorAvailabilityPanel.this,
                            cause instanceof MedicareException ? cause.getMessage() : cause.getMessage());
                }
            }
        }.execute();
    }
}

package com.medicare.ui.doctor;

import com.medicare.model.Appointment;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.service.AppointmentService;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import com.medicare.util.DateTimeUtil;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Full doctor appointment workbench: search/filter, inspect patient details,
 * update appointment status, and write clinical consultation records.
 */
public class DoctorAppointmentsPanel extends JPanel implements RefreshableView {

    private final AppointmentService appointmentService = new AppointmentService();

    private final JTextField searchField = UIHelper.styledTextField("Search patient or booking code...");
    private final JComboBox<String> statusBox = new JComboBox<>(
            new String[]{"ALL", "CONFIRMED", "PENDING", "COMPLETED", "CANCELLED"});

    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private List<Appointment> allAppointments = new ArrayList<>();
    private List<Appointment> filteredAppointments = new ArrayList<>();

    public DoctorAppointmentsPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemePalette.CANVAS_BG);

        RoundedPanel card = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel toolbar = new JPanel(new BorderLayout(0, 10));
        toolbar.setOpaque(false);

        JLabel title = new JLabel("Assigned Patient Appointments");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel controlsBar = new JPanel(new BorderLayout(10, 0));
        controlsBar.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftFilters.setOpaque(false);
        searchField.setPreferredSize(new java.awt.Dimension(190, 36));
        searchField.addActionListener(e -> applyFilters());
        statusBox.setFont(UIFonts.BODY);
        statusBox.addActionListener(e -> applyFilters());
        JButton filterBtn = UIHelper.secondaryButton("Search");
        filterBtn.addActionListener(e -> applyFilters());
        leftFilters.add(searchField);
        leftFilters.add(statusBox);
        leftFilters.add(filterBtn);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        JButton detailsBtn = UIHelper.primaryButton("Details & Notes");
        detailsBtn.addActionListener(e -> openDetailsAndRecord());
        JButton confirmBtn = UIHelper.secondaryButton("Mark Confirmed");
        confirmBtn.addActionListener(e -> updateSelectedStatus(AppointmentStatus.CONFIRMED));
        JButton completeBtn = UIHelper.tealButton("Mark Completed");
        completeBtn.addActionListener(e -> updateSelectedStatus(AppointmentStatus.COMPLETED));
        JButton cancelBtn = UIHelper.dangerButton("Cancel");
        cancelBtn.addActionListener(e -> updateSelectedStatus(AppointmentStatus.CANCELLED));

        controls.add(detailsBtn);
        controls.add(confirmBtn);
        controls.add(completeBtn);
        controls.add(cancelBtn);

        controlsBar.add(leftFilters, BorderLayout.WEST);
        controlsBar.add(controls, BorderLayout.EAST);

        toolbar.add(title, BorderLayout.NORTH);
        toolbar.add(controlsBar, BorderLayout.CENTER);

        String[] cols = {"Booking Code", "Patient Name", "Phone", "Date", "Time", "Reason", "Status"};
        tableModel = new DefaultTableModel(cols, 0);
        table = new ModernTable(tableModel);
        table.attachStatusBadgeRenderer(6);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        new SwingWorker<List<Appointment>, Void>() {
            @Override
            protected List<Appointment> doInBackground() throws Exception {
                return appointmentService.getAppointmentsForCurrentUser();
            }

            @Override
            protected void done() {
                try {
                    allAppointments = get();
                    applyFilters();
                } catch (Exception ex) {
                    UIHelper.showError(DoctorAppointmentsPanel.this, "Failed to load appointments: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void applyFilters() {
        String q = searchField.getText().trim().toLowerCase();
        String status = (String) statusBox.getSelectedItem();

        filteredAppointments = new ArrayList<>();
        tableModel.setRowCount(0);
        for (Appointment a : allAppointments) {
            boolean okStatus = "ALL".equals(status) || a.getStatus().name().equals(status);
            boolean okQuery = q.isEmpty()
                    || a.getBookingCode().toLowerCase().contains(q)
                    || a.getPatientName().toLowerCase().contains(q)
                    || (a.getReason() != null && a.getReason().toLowerCase().contains(q));
            if (okStatus && okQuery) {
                filteredAppointments.add(a);
                tableModel.addRow(new Object[]{
                        a.getBookingCode(),
                        a.getPatientName(),
                        a.getPatientPhone(),
                        DateTimeUtil.formatDate(a.getAppointmentDate()),
                        DateTimeUtil.formatTime(a.getAppointmentTime()),
                        a.getReason(),
                        a.getStatus().name()
                });
            }
        }
    }

    private Appointment selectedAppointment() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIHelper.showError(this, "Please select an appointment row first.");
            return null;
        }
        return filteredAppointments.get(table.convertRowIndexToModel(row));
    }

    private void openDetailsAndRecord() {
        Appointment appt = selectedAppointment();
        if (appt == null) {
            return;
        }
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        new MedicalRecordDialog(owner, appt, this::refreshData).setVisible(true);
    }

    private void updateSelectedStatus(AppointmentStatus newStatus) {
        Appointment appt = selectedAppointment();
        if (appt == null) {
            return;
        }
        if (newStatus == AppointmentStatus.CANCELLED
                && !UIHelper.confirmAction(this, "Cancel appointment " + appt.getBookingCode() + "?")) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                appointmentService.updateAppointmentStatus(appt.getAppointmentId(), newStatus, null);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UIHelper.showSuccess(DoctorAppointmentsPanel.this,
                            "Status updated to " + newStatus.getDisplayName() + ".");
                    refreshData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UIHelper.showError(DoctorAppointmentsPanel.this, cause.getMessage());
                }
            }
        }.execute();
    }
}

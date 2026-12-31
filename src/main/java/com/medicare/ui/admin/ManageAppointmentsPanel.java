package com.medicare.ui.admin;

import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.Doctor;
import com.medicare.model.Patient;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.service.AppointmentService;
import com.medicare.service.BillingService;
import com.medicare.service.DoctorService;
import com.medicare.service.PatientService;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Admin Appointment Management panel: filter all bookings, update statuses, book for patients, or generate bills.
 */
public class ManageAppointmentsPanel extends JPanel implements RefreshableView {

    private final AppointmentService appointmentService = new AppointmentService();
    private final PatientService patientService = new PatientService();
    private final DoctorService doctorService = new DoctorService();
    private final BillingService billingService = new BillingService();

    private final JTextField searchField = UIHelper.styledTextField("Search booking code, patient, doctor...");
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"ALL", "CONFIRMED", "PENDING", "COMPLETED", "CANCELLED"});

    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private List<Appointment> allAppointments = new ArrayList<>();
    private List<Appointment> filtered = new ArrayList<>();

    public ManageAppointmentsPanel() {
        setLayout(new BorderLayout());
        setBackground(ThemePalette.CANVAS_BG);

        RoundedPanel card = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel toolbar = new JPanel(new BorderLayout(0, 10));
        toolbar.setOpaque(false);
        JLabel title = new JLabel("All Hospital Appointments");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel controlsBar = new JPanel(new BorderLayout(10, 0));
        controlsBar.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftFilters.setOpaque(false);
        searchField.addActionListener(e -> applyFilters());
        statusFilter.setFont(UIFonts.BODY);
        statusFilter.addActionListener(e -> applyFilters());
        leftFilters.add(searchField);
        leftFilters.add(statusFilter);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton bookBtn = UIHelper.tealButton("+ Book for Patient");
        bookBtn.addActionListener(e -> openAdminBookDialog());
        JButton confirmBtn = UIHelper.secondaryButton("Confirm");
        confirmBtn.addActionListener(e -> updateStatus(AppointmentStatus.CONFIRMED));
        JButton completeBtn = UIHelper.primaryButton("Complete");
        completeBtn.addActionListener(e -> updateStatus(AppointmentStatus.COMPLETED));
        JButton billBtn = UIHelper.secondaryButton("Generate Bill");
        billBtn.addActionListener(e -> quickGenerateBill());
        JButton cancelBtn = UIHelper.dangerButton("Cancel");
        cancelBtn.addActionListener(e -> updateStatus(AppointmentStatus.CANCELLED));

        actions.add(bookBtn);
        actions.add(confirmBtn);
        actions.add(completeBtn);
        actions.add(billBtn);
        actions.add(cancelBtn);

        controlsBar.add(leftFilters, BorderLayout.WEST);
        controlsBar.add(actions, BorderLayout.EAST);

        toolbar.add(title, BorderLayout.NORTH);
        toolbar.add(controlsBar, BorderLayout.CENTER);

        String[] cols = {"Code", "Patient", "Doctor", "Department", "Date", "Time", "Reason", "Status"};
        tableModel = new DefaultTableModel(cols, 0);
        table = new ModernTable(tableModel);
        table.attachStatusBadgeRenderer(7);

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
                    UIHelper.showError(ManageAppointmentsPanel.this, "Failed to load appointments: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void applyFilters() {
        String q = searchField.getText().trim().toLowerCase();
        String status = (String) statusFilter.getSelectedItem();

        filtered = new ArrayList<>();
        tableModel.setRowCount(0);
        for (Appointment a : allAppointments) {
            boolean okStatus = "ALL".equals(status) || a.getStatus().name().equals(status);
            boolean okQuery = q.isEmpty()
                    || a.getBookingCode().toLowerCase().contains(q)
                    || a.getPatientName().toLowerCase().contains(q)
                    || a.getDoctorName().toLowerCase().contains(q)
                    || a.getDoctorSpecialization().toLowerCase().contains(q);
            if (okStatus && okQuery) {
                filtered.add(a);
                tableModel.addRow(new Object[]{
                        a.getBookingCode(),
                        a.getPatientName(),
                        a.getDoctorName(),
                        a.getDoctorSpecialization(),
                        DateTimeUtil.formatDate(a.getAppointmentDate()),
                        DateTimeUtil.formatTime(a.getAppointmentTime()),
                        a.getReason(),
                        a.getStatus().name()
                });
            }
        }
    }

    private Appointment selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIHelper.showError(this, "Select an appointment row first.");
            return null;
        }
        return filtered.get(table.convertRowIndexToModel(row));
    }

    private void updateStatus(AppointmentStatus status) {
        Appointment a = selected();
        if (a == null) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                appointmentService.updateAppointmentStatus(a.getAppointmentId(), status, null);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshData();
                } catch (Exception ex) {
                    UIHelper.showError(ManageAppointmentsPanel.this, ex.getMessage());
                }
            }
        }.execute();
    }

    private void quickGenerateBill() {
        Appointment a = selected();
        if (a == null) return;
        String extraStr = JOptionPane.showInputDialog(this,
                "Additional / Lab Charges (INR) for " + a.getBookingCode() + ":", "0.00");
        if (extraStr == null) return;
        try {
            BigDecimal extra = new BigDecimal(extraStr.trim());
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    billingService.generateBill(a.getAppointmentId(), extra, BigDecimal.ZERO, "Generated by Admin");
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        UIHelper.showSuccess(ManageAppointmentsPanel.this,
                                "Invoice generated for " + a.getBookingCode() + ". Open Billing module to view/print.");
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        UIHelper.showError(ManageAppointmentsPanel.this,
                                cause instanceof MedicareException ? cause.getMessage() : cause.getMessage());
                    }
                }
            }.execute();
        } catch (NumberFormatException ex) {
            UIHelper.showError(this, "Enter a valid numeric amount.");
        }
    }

    private void openAdminBookDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        new SwingWorker<BookDialogData, Void>() {
            @Override
            protected BookDialogData doInBackground() throws Exception {
                return new BookDialogData(patientService.getAllPatients(), doctorService.getAvailableDoctors("All"));
            }

            @Override
            protected void done() {
                try {
                    BookDialogData data = get();
                    showBookDialog(owner, data.patients(), data.doctors());
                } catch (Exception ex) {
                    UIHelper.showError(ManageAppointmentsPanel.this, "Unable to open booking form: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void showBookDialog(Frame owner, List<Patient> patients, List<Doctor> doctors) {
        JDialog dlg = new JDialog(owner, "Book Appointment (Admin)", true);
        dlg.setSize(480, 400);
        dlg.setLocationRelativeTo(owner);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Patient> patBox = new JComboBox<>(patients.toArray(new Patient[0]));
        JComboBox<Doctor> docBox = new JComboBox<>(doctors.toArray(new Doctor[0]));
        JTextField dateFld = UIHelper.styledTextField("YYYY-MM-DD");
        dateFld.setText(LocalDate.now().plusDays(1).toString());
        JComboBox<LocalTime> slotBox = new JComboBox<>();
        JTextField reasonFld = UIHelper.styledTextField("Visit reason");

        Runnable loadSlots = () -> {
            Doctor d = (Doctor) docBox.getSelectedItem();
            if (d == null) return;
            try {
                LocalDate dt = LocalDate.parse(dateFld.getText().trim());
                List<LocalTime> slots = appointmentService.getAvailableTimeSlots(d.getDoctorId(), dt);
                slotBox.removeAllItems();
                for (LocalTime t : slots) {
                    slotBox.addItem(t);
                }
            } catch (Exception ignored) {
                slotBox.removeAllItems();
            }
        };
        docBox.addActionListener(e -> loadSlots.run());
        dateFld.addActionListener(e -> loadSlots.run());
        loadSlots.run();

        int r = 0;
        addField(form, gbc, r++, "Patient", patBox);
        addField(form, gbc, r++, "Doctor", docBox);
        addField(form, gbc, r++, "Date (YYYY-MM-DD)", dateFld);
        addField(form, gbc, r++, "Available Slot", slotBox);
        addField(form, gbc, r++, "Reason *", reasonFld);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        JButton refreshSlotsBtn = UIHelper.secondaryButton("Check Slots");
        refreshSlotsBtn.addActionListener(e -> loadSlots.run());
        JButton cancel = UIHelper.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton book = UIHelper.tealButton("Confirm Booking");

        book.addActionListener(e -> {
            Patient p = (Patient) patBox.getSelectedItem();
            Doctor d = (Doctor) docBox.getSelectedItem();
            LocalTime t = (LocalTime) slotBox.getSelectedItem();
            if (p == null || d == null || t == null) {
                UIHelper.showError(dlg, "Select patient, doctor, and an available time slot.");
                return;
            }
            try {
                LocalDate dt = LocalDate.parse(dateFld.getText().trim());
                Appointment booked = appointmentService.bookAppointment(
                        p.getPatientId(), d.getDoctorId(), dt, t, reasonFld.getText());
                dlg.dispose();
                UIHelper.showSuccess(ManageAppointmentsPanel.this,
                        "Booked " + booked.getBookingCode() + " successfully.");
                refreshData();
            } catch (Exception ex) {
                UIHelper.showError(dlg, ex.getMessage());
            }
        });

        footer.add(refreshSlotsBtn);
        footer.add(cancel);
        footer.add(book);
        dlg.add(form, BorderLayout.CENTER);
        dlg.add(footer, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void addField(JPanel p, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.35;
        p.add(UIHelper.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        p.add(comp, gbc);
    }

    private record BookDialogData(List<Patient> patients, List<Doctor> doctors) {
    }
}

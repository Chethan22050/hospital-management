package com.medicare.ui.patient;

import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.MedicalRecord;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.service.AppointmentService;
import com.medicare.service.MedicalRecordService;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import com.medicare.util.DateTimeUtil;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Displays patient appointment history and linked medical records with search, filtering, and cancellation.
 */
public class PatientHistoryPanel extends JPanel implements RefreshableView {

    private final AppointmentService appointmentService = new AppointmentService();
    private final MedicalRecordService recordService = new MedicalRecordService();

    private final JTextField searchField = UIHelper.styledTextField("Filter by doctor or booking code...");
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"ALL", "CONFIRMED", "PENDING", "COMPLETED", "CANCELLED"});

    private final DefaultTableModel apptModel;
    private final ModernTable apptTable;
    private final DefaultTableModel recordModel;

    private List<Appointment> allAppointments = new ArrayList<>();
    private List<Appointment> filteredAppointments = new ArrayList<>();

    public PatientHistoryPanel() {
        setLayout(new GridLayout(2, 1, 0, 16));
        setBackground(ThemePalette.CANVAS_BG);

        // Top Card: Appointment History
        RoundedPanel apptCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        apptCard.setLayout(new BorderLayout(0, 12));
        apptCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JLabel title = new JLabel("My Appointment History");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        searchField.addActionListener(e -> applyFilter());
        statusFilter.setFont(UIFonts.BODY);
        statusFilter.addActionListener(e -> applyFilter());
        JButton searchBtn = UIHelper.secondaryButton("Filter");
        searchBtn.addActionListener(e -> applyFilter());
        JButton viewRecBtn = UIHelper.primaryButton("View Prescription");
        viewRecBtn.addActionListener(e -> viewSelectedMedicalRecord());
        JButton cancelBtn = UIHelper.dangerButton("Cancel Appointment");
        cancelBtn.addActionListener(e -> cancelSelectedAppointment());

        controls.add(searchField);
        controls.add(statusFilter);
        controls.add(searchBtn);
        controls.add(viewRecBtn);
        controls.add(cancelBtn);

        toolbar.add(title, BorderLayout.WEST);
        toolbar.add(controls, BorderLayout.EAST);

        String[] apptCols = {"Code", "Doctor", "Specialization", "Date", "Time", "Reason", "Status"};
        apptModel = new DefaultTableModel(apptCols, 0);
        apptTable = new ModernTable(apptModel);
        apptTable.attachStatusBadgeRenderer(6);

        apptCard.add(toolbar, BorderLayout.NORTH);
        apptCard.add(ModernTable.wrapInScrollPane(apptTable), BorderLayout.CENTER);

        // Bottom Card: Medical Records & Prescriptions
        RoundedPanel recordCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        recordCard.setLayout(new BorderLayout(0, 10));
        recordCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel recTitle = new JLabel("My Consultation & Prescription Records");
        recTitle.setFont(UIFonts.CARD_TITLE);
        recTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        String[] recCols = {"Visit Date", "Booking Code", "Doctor", "Diagnosis", "Prescription", "Follow-up"};
        recordModel = new DefaultTableModel(recCols, 0);
        ModernTable recordTable = new ModernTable(recordModel);

        recordCard.add(recTitle, BorderLayout.NORTH);
        recordCard.add(ModernTable.wrapInScrollPane(recordTable), BorderLayout.CENTER);

        add(apptCard);
        add(recordCard);
    }

    @Override
    public void refreshData() {
        new SwingWorker<HistoryPayload, Void>() {
            @Override
            protected HistoryPayload doInBackground() throws Exception {
                return new HistoryPayload(
                        appointmentService.getAppointmentsForCurrentUser(),
                        recordService.getRecordsForCurrentUser()
                );
            }

            @Override
            protected void done() {
                try {
                    HistoryPayload data = get();
                    allAppointments = data.appointments();
                    applyFilter();

                    recordModel.setRowCount(0);
                    for (MedicalRecord r : data.records()) {
                        recordModel.addRow(new Object[]{
                                DateTimeUtil.formatDate(r.getAppointmentDate()),
                                r.getBookingCode(),
                                r.getDoctorName(),
                                r.getDiagnosis(),
                                r.getPrescription(),
                                DateTimeUtil.formatDate(r.getFollowUpDate())
                        });
                    }
                } catch (Exception ex) {
                    UIHelper.showError(PatientHistoryPanel.this, "Failed to load history: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void applyFilter() {
        String q = searchField.getText().trim().toLowerCase();
        String statusSel = (String) statusFilter.getSelectedItem();

        filteredAppointments = new ArrayList<>();
        apptModel.setRowCount(0);
        for (Appointment a : allAppointments) {
            boolean matchesStatus = "ALL".equals(statusSel) || a.getStatus().name().equals(statusSel);
            boolean matchesQuery = q.isEmpty()
                    || a.getBookingCode().toLowerCase().contains(q)
                    || a.getDoctorName().toLowerCase().contains(q)
                    || a.getDoctorSpecialization().toLowerCase().contains(q);
            if (matchesStatus && matchesQuery) {
                filteredAppointments.add(a);
                apptModel.addRow(new Object[]{
                        a.getBookingCode(),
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

    private Appointment getSelectedAppointment() {
        int viewRow = apptTable.getSelectedRow();
        if (viewRow < 0) {
            UIHelper.showError(this, "Please select an appointment row first.");
            return null;
        }
        int modelRow = apptTable.convertRowIndexToModel(viewRow);
        return filteredAppointments.get(modelRow);
    }

    private void cancelSelectedAppointment() {
        Appointment appt = getSelectedAppointment();
        if (appt == null) {
            return;
        }
        if (appt.getStatus() == AppointmentStatus.COMPLETED || appt.getStatus() == AppointmentStatus.CANCELLED) {
            UIHelper.showError(this, "Only Pending or Confirmed appointments can be cancelled.");
            return;
        }
        if (!UIHelper.confirmAction(this, "Cancel appointment " + appt.getBookingCode() + " with " + appt.getDoctorName() + "?")) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                appointmentService.cancelAppointment(appt.getAppointmentId(), "Cancelled by patient");
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UIHelper.showSuccess(PatientHistoryPanel.this, "Appointment cancelled successfully.");
                    refreshData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UIHelper.showError(PatientHistoryPanel.this, cause.getMessage());
                }
            }
        }.execute();
    }

    private void viewSelectedMedicalRecord() {
        Appointment appt = getSelectedAppointment();
        if (appt == null) {
            return;
        }

        new SwingWorker<Optional<MedicalRecord>, Void>() {
            @Override
            protected Optional<MedicalRecord> doInBackground() throws Exception {
                return recordService.getByAppointmentId(appt.getAppointmentId());
            }

            @Override
            protected void done() {
                try {
                    Optional<MedicalRecord> opt = get();
                    if (opt.isEmpty()) {
                        UIHelper.showError(PatientHistoryPanel.this,
                                "No medical record or prescription has been recorded for " + appt.getBookingCode() + " yet.");
                        return;
                    }
                    MedicalRecord r = opt.get();
                    String msg = String.format("""
                            <html><div style='font-family:Segoe UI;width:360px;'>
                              <h3 style='color:#1565C0;margin:0 0 8px 0;'>Consultation Record (%s)</h3>
                              <p><b>Doctor:</b> %s<br>
                              <b>Visit Date:</b> %s</p>
                              <p><b>Diagnosis:</b> %s<br>
                              <b>Symptoms:</b> %s<br>
                              <b>Prescription:</b> %s<br>
                              <b>Follow-up Date:</b> %s</p>
                            </div></html>
                            """,
                            r.getBookingCode(),
                            r.getDoctorName(),
                            DateTimeUtil.formatDate(r.getAppointmentDate()),
                            r.getDiagnosis(),
                            r.getSymptoms() != null && !r.getSymptoms().isBlank() ? r.getSymptoms() : "-",
                            r.getPrescription(),
                            DateTimeUtil.formatDate(r.getFollowUpDate()));
                    JOptionPane.showMessageDialog(PatientHistoryPanel.this, msg,
                            "Medical Record Details", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof MedicareException) ? cause.getMessage() : "Error: " + cause.getMessage();
                    UIHelper.showError(PatientHistoryPanel.this, msg);
                }
            }
        }.execute();
    }

    private record HistoryPayload(List<Appointment> appointments, List<MedicalRecord> records) {
    }
}

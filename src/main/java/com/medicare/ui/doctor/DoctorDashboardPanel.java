package com.medicare.ui.doctor;

import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.Doctor;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.security.SessionContext;
import com.medicare.service.AppointmentService;
import com.medicare.service.DoctorService;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.StatCard;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.shell.MainDashboardFrame;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import com.medicare.util.DateTimeUtil;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Doctor Overview Dashboard displaying daily queue, KPIs, and availability toggle.
 */
public class DoctorDashboardPanel extends JPanel implements RefreshableView {

    private final MainDashboardFrame shell;
    private final AppointmentService appointmentService = new AppointmentService();
    private final DoctorService doctorService = new DoctorService();

    private final StatCard todayCard;
    private final StatCard upcomingCard;
    private final StatCard completedCard;
    private final StatCard feeCard;
    private final JCheckBox availableCheckBox = new JCheckBox("Accepting New Appointments");

    private final DefaultTableModel queueModel;
    private final ModernTable queueTable;
    private List<Appointment> todayAppointments = new ArrayList<>();

    public DoctorDashboardPanel(MainDashboardFrame shell) {
        this.shell = shell;
        setLayout(new BorderLayout(0, 16));
        setBackground(ThemePalette.CANVAS_BG);

        Doctor doc = (Doctor) SessionContext.getCurrentUser();

        // Top Greeting & Availability Toggle Card
        RoundedPanel banner = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        banner.setLayout(new BorderLayout(16, 8));
        banner.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel nameLbl = new JLabel(doc != null ? doc.getFullName() : "Doctor Portal");
        nameLbl.setFont(UIFonts.PAGE_TITLE);
        nameLbl.setForeground(ThemePalette.TEXT_PRIMARY);
        JLabel subLbl = new JLabel(doc != null
                ? "<html>" + doc.getSpecialization() + " &middot; " + doc.getQualification()
                        + " &middot; Room " + doc.getRoomNumber() + "</html>"
                : "");
        subLbl.setFont(UIFonts.SUBTITLE);
        subLbl.setForeground(ThemePalette.TEXT_MUTED);
        left.add(nameLbl);
        left.add(subLbl);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        availableCheckBox.setFont(UIFonts.BODY_BOLD);
        availableCheckBox.setOpaque(false);
        availableCheckBox.setSelected(doc == null || doc.isAvailable());
        availableCheckBox.addActionListener(e -> toggleAvailability());

        JButton availBtn = UIHelper.secondaryButton("Weekly Schedule");
        availBtn.addActionListener(e -> shell.navigateTo("DOCTOR_AVAILABILITY"));
        right.add(availableCheckBox);
        right.add(availBtn);

        banner.add(left, BorderLayout.CENTER);
        banner.add(right, BorderLayout.EAST);

        // KPI Row
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        todayCard = new StatCard("Today's Queue", "0", "Scheduled today", "CLOCK", ThemePalette.PRIMARY_BLUE_SOFT, ThemePalette.PRIMARY_BLUE);
        upcomingCard = new StatCard("Active Bookings", "0", "Pending / Confirmed", "CAL", ThemePalette.TEAL_SOFT, ThemePalette.TEAL_TEXT);
        completedCard = new StatCard("Completed Visits", "0", "Total visits", "CHECK", ThemePalette.INFO_BG, ThemePalette.INFO_TEXT);
        feeCard = new StatCard("Consultation Fee",
                doc != null ? DateTimeUtil.formatCurrency(doc.getConsultationFee()) : "₹0",
                "Standard visit rate", "MONEY", ThemePalette.WARNING_BG, ThemePalette.WARNING_TEXT);
        kpis.add(todayCard);
        kpis.add(upcomingCard);
        kpis.add(completedCard);
        kpis.add(feeCard);

        JPanel topStack = new JPanel(new BorderLayout(0, 14));
        topStack.setOpaque(false);
        topStack.add(banner, BorderLayout.NORTH);
        topStack.add(kpis, BorderLayout.CENTER);

        // Today's Patient Queue Card
        RoundedPanel queueCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        queueCard.setLayout(new BorderLayout(0, 12));
        queueCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel qHeader = new JPanel(new BorderLayout());
        qHeader.setOpaque(false);
        JLabel qTitle = new JLabel("Today's Patient Queue");
        qTitle.setFont(UIFonts.CARD_TITLE);
        qTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel qActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        qActions.setOpaque(false);
        JButton consultBtn = UIHelper.tealButton("Add Diagnosis & Complete");
        consultBtn.addActionListener(e -> openConsultationForSelected());
        JButton allBtn = UIHelper.secondaryButton("View All Appointments");
        allBtn.addActionListener(e -> shell.navigateTo("DOCTOR_APPOINTMENTS"));
        qActions.add(allBtn);
        qActions.add(consultBtn);

        qHeader.add(qTitle, BorderLayout.WEST);
        qHeader.add(qActions, BorderLayout.EAST);

        String[] cols = {"Code", "Time", "Patient Name", "Phone", "Reason", "Status"};
        queueModel = new DefaultTableModel(cols, 0);
        queueTable = new ModernTable(queueModel);
        queueTable.attachStatusBadgeRenderer(5);

        queueCard.add(qHeader, BorderLayout.NORTH);
        queueCard.add(ModernTable.wrapInScrollPane(queueTable), BorderLayout.CENTER);

        add(topStack, BorderLayout.NORTH);
        add(queueCard, BorderLayout.CENTER);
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
                    List<Appointment> all = get();
                    LocalDate today = LocalDate.now();
                    todayAppointments = new ArrayList<>();
                    queueModel.setRowCount(0);

                    int todayCount = 0;
                    int activeCount = 0;
                    int completedCount = 0;

                    for (Appointment a : all) {
                        if (a.getStatus() == AppointmentStatus.CONFIRMED || a.getStatus() == AppointmentStatus.PENDING) {
                            activeCount++;
                        } else if (a.getStatus() == AppointmentStatus.COMPLETED) {
                            completedCount++;
                        }
                        if (today.equals(a.getAppointmentDate()) && a.getStatus() != AppointmentStatus.CANCELLED) {
                            todayCount++;
                            todayAppointments.add(a);
                            queueModel.addRow(new Object[]{
                                    a.getBookingCode(),
                                    DateTimeUtil.formatTime(a.getAppointmentTime()),
                                    a.getPatientName(),
                                    a.getPatientPhone(),
                                    a.getReason(),
                                    a.getStatus().name()
                            });
                        }
                    }

                    todayCard.setValue(String.valueOf(todayCount));
                    upcomingCard.setValue(String.valueOf(activeCount));
                    completedCard.setValue(String.valueOf(completedCount));
                } catch (Exception ex) {
                    UIHelper.showError(DoctorDashboardPanel.this, "Unable to load doctor dashboard: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void toggleAvailability() {
        if (!(SessionContext.getCurrentUser() instanceof Doctor doc)) {
            return;
        }
        boolean flag = availableCheckBox.isSelected();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                doctorService.setDoctorAvailabilityFlag(doc.getDoctorId(), flag);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    availableCheckBox.setSelected(!flag);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UIHelper.showError(DoctorDashboardPanel.this,
                            cause instanceof MedicareException ? cause.getMessage() : "Update failed");
                }
            }
        }.execute();
    }

    private void openConsultationForSelected() {
        int viewRow = queueTable.getSelectedRow();
        if (viewRow < 0) {
            UIHelper.showError(this, "Select a patient appointment from today's queue first.");
            return;
        }
        Appointment appt = todayAppointments.get(queueTable.convertRowIndexToModel(viewRow));
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        new MedicalRecordDialog(owner, appt, this::refreshData).setVisible(true);
    }
}

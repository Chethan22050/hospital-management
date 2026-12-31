package com.medicare.ui.patient;

import com.medicare.model.Appointment;
import com.medicare.model.Bill;
import com.medicare.model.Patient;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.model.enums.BillStatus;
import com.medicare.security.SessionContext;
import com.medicare.service.AppointmentService;
import com.medicare.service.BillingService;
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
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Patient Overview Dashboard displaying personalized KPIs, quick actions, and upcoming visits.
 */
public class PatientDashboardPanel extends JPanel implements RefreshableView {

    private final MainDashboardFrame shell;
    private final AppointmentService appointmentService = new AppointmentService();
    private final BillingService billingService = new BillingService();

    private final StatCard totalCard;
    private final StatCard upcomingCard;
    private final StatCard completedCard;
    private final StatCard pendingBillsCard;

    private final DefaultTableModel tableModel;

    public PatientDashboardPanel(MainDashboardFrame shell) {
        this.shell = shell;
        setLayout(new BorderLayout(0, 18));
        setBackground(ThemePalette.CANVAS_BG);

        // Welcome Banner Card
        RoundedPanel banner = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        banner.setLayout(new BorderLayout(16, 8));
        banner.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        Patient p = (Patient) SessionContext.getCurrentUser();
        JPanel bannerText = new JPanel();
        bannerText.setOpaque(false);
        bannerText.setLayout(new BoxLayout(bannerText, BoxLayout.Y_AXIS));

        JLabel welcomeLbl = new JLabel("Hello, " + (p != null ? p.getFullName() : "Patient"));
        welcomeLbl.setFont(UIFonts.PAGE_TITLE);
        welcomeLbl.setForeground(ThemePalette.TEXT_PRIMARY);
        String meta = p != null
                ? String.format("<html>Blood Group: %s &middot; Age: %d yrs &middot; Phone: %s</html>",
                p.getBloodGroup(), p.getAge(), p.getPhone())
                : "";
        JLabel metaLbl = new JLabel(meta);
        metaLbl.setFont(UIFonts.SUBTITLE);
        metaLbl.setForeground(ThemePalette.TEXT_MUTED);
        bannerText.add(welcomeLbl);
        bannerText.add(metaLbl);

        JPanel ctaPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        ctaPanel.setOpaque(false);
        JButton bookBtn = UIHelper.tealButton("+ Book New Appointment");
        bookBtn.addActionListener(e -> shell.navigateTo("BOOK_APPOINTMENT"));
        JButton historyBtn = UIHelper.secondaryButton("View Full History");
        historyBtn.addActionListener(e -> shell.navigateTo("MY_APPOINTMENTS"));
        ctaPanel.add(historyBtn);
        ctaPanel.add(bookBtn);

        banner.add(bannerText, BorderLayout.CENTER);
        banner.add(ctaPanel, BorderLayout.EAST);

        // KPI Cards Grid
        JPanel statsRow = new JPanel(new GridLayout(1, 4, 14, 0));
        statsRow.setOpaque(false);
        totalCard = new StatCard("Total Appointments", "0", "All bookings", "CAL", ThemePalette.PRIMARY_BLUE_SOFT, ThemePalette.PRIMARY_BLUE);
        upcomingCard = new StatCard("Upcoming Confirmed", "0", "Scheduled visits", "CLOCK", ThemePalette.TEAL_SOFT, ThemePalette.TEAL_TEXT);
        completedCard = new StatCard("Completed Visits", "0", "With clinic notes", "CHECK", ThemePalette.INFO_BG, ThemePalette.INFO_TEXT);
        pendingBillsCard = new StatCard("Pending Balance", "₹0.00", "Unpaid invoices", "MONEY", ThemePalette.WARNING_BG, ThemePalette.WARNING_TEXT);
        statsRow.add(totalCard);
        statsRow.add(upcomingCard);
        statsRow.add(completedCard);
        statsRow.add(pendingBillsCard);

        JPanel topStack = new JPanel(new BorderLayout(0, 14));
        topStack.setOpaque(false);
        topStack.add(banner, BorderLayout.NORTH);
        topStack.add(statsRow, BorderLayout.CENTER);

        // Upcoming Appointments Card
        RoundedPanel tableCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel tblTitle = new JLabel("Recent & Upcoming Appointments");
        tblTitle.setFont(UIFonts.CARD_TITLE);
        tblTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        String[] cols = {"Booking Code", "Doctor", "Specialization", "Date", "Time", "Room", "Status"};
        tableModel = new DefaultTableModel(cols, 0);
        ModernTable table = new ModernTable(tableModel);
        table.attachStatusBadgeRenderer(6);

        tableCard.add(tblTitle, BorderLayout.NORTH);
        tableCard.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);

        add(topStack, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        new SwingWorker<DashboardPayload, Void>() {
            @Override
            protected DashboardPayload doInBackground() throws Exception {
                List<Appointment> appts = appointmentService.getAppointmentsForCurrentUser();
                List<Bill> bills = billingService.getBillsForCurrentUser();
                return new DashboardPayload(appts, bills);
            }

            @Override
            protected void done() {
                try {
                    DashboardPayload payload = get();
                    int total = payload.appts().size();
                    int upcoming = 0;
                    int completed = 0;
                    tableModel.setRowCount(0);

                    for (Appointment a : payload.appts()) {
                        if (a.getStatus() == AppointmentStatus.CONFIRMED || a.getStatus() == AppointmentStatus.PENDING) {
                            upcoming++;
                        } else if (a.getStatus() == AppointmentStatus.COMPLETED) {
                            completed++;
                        }
                        tableModel.addRow(new Object[]{
                                a.getBookingCode(),
                                a.getDoctorName(),
                                a.getDoctorSpecialization(),
                                DateTimeUtil.formatDate(a.getAppointmentDate()),
                                DateTimeUtil.formatTime(a.getAppointmentTime()),
                                a.getRoomNumber(),
                                a.getStatus().name()
                        });
                    }

                    BigDecimal due = BigDecimal.ZERO;
                    for (Bill b : payload.bills()) {
                        if (b.getBillStatus() == BillStatus.UNPAID || b.getBillStatus() == BillStatus.PARTIAL) {
                            due = due.add(b.getBalanceDue());
                        }
                    }

                    totalCard.setValue(String.valueOf(total));
                    upcomingCard.setValue(String.valueOf(upcoming));
                    completedCard.setValue(String.valueOf(completed));
                    pendingBillsCard.setValue(DateTimeUtil.formatCurrency(due));
                } catch (Exception ex) {
                    UIHelper.showError(PatientDashboardPanel.this, "Could not load dashboard: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private record DashboardPayload(List<Appointment> appts, List<Bill> bills) {
    }
}

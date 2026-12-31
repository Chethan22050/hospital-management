package com.medicare.ui.admin;

import com.medicare.model.Appointment;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.service.DashboardService;
import com.medicare.ui.components.MiniChartPanel;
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
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Administrator Dashboard showcasing KPIs, Java2D Appointment Statistics Charts,
 * and Today's Live Schedule Table.
 */
public class AdminOverviewPanel extends JPanel implements RefreshableView {

    private final DashboardService dashboardService = new DashboardService();

    private final StatCard patientsCard;
    private final StatCard doctorsCard;
    private final StatCard todayCard;
    private final StatCard pendingCard;
    private final StatCard completedCard;

    private final MiniChartPanel deptChart = new MiniChartPanel("Appointments by Specialization");
    private final MiniChartPanel statusChart = new MiniChartPanel("Appointment Status Breakdown");
    private final JLabel revenueBanner = new JLabel("Total Collected Revenue: ₹0.00");
    private final DefaultTableModel todayTableModel;

    public AdminOverviewPanel(MainDashboardFrame shell) {
        setLayout(new BorderLayout(0, 16));
        setBackground(ThemePalette.CANVAS_BG);

        // Top 5 KPI Cards
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        kpiGrid.setOpaque(false);
        patientsCard = new StatCard("Total Patients", "0", "Registered", "USERS", ThemePalette.PRIMARY_BLUE_SOFT, ThemePalette.PRIMARY_BLUE);
        doctorsCard = new StatCard("Total Doctors", "0", "Active specialists", "DOCTOR", ThemePalette.TEAL_SOFT, ThemePalette.TEAL_TEXT);
        todayCard = new StatCard("Today's Appts", "0", "Scheduled today", "CLOCK", ThemePalette.INFO_BG, ThemePalette.INFO_TEXT);
        pendingCard = new StatCard("Pending / Conf.", "0", "Awaiting visit", "CAL", ThemePalette.WARNING_BG, ThemePalette.WARNING_TEXT);
        completedCard = new StatCard("Completed", "0", "Finished visits", "CHECK", ThemePalette.TEAL_SOFT, ThemePalette.TEAL_TEXT);
        kpiGrid.add(patientsCard);
        kpiGrid.add(doctorsCard);
        kpiGrid.add(todayCard);
        kpiGrid.add(pendingCard);
        kpiGrid.add(completedCard);

        // Middle Charts Row
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        chartsRow.setOpaque(false);
        chartsRow.add(deptChart);
        chartsRow.add(statusChart);

        // Bottom Today's Schedule + Quick Actions
        RoundedPanel todayCardPanel = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        todayCardPanel.setLayout(new BorderLayout(0, 10));
        todayCardPanel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setOpaque(false);
        JLabel tblTitle = new JLabel("Today's Hospital Schedule");
        tblTitle.setFont(UIFonts.CARD_TITLE);
        tblTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);
        revenueBanner.setFont(UIFonts.BODY_BOLD);
        revenueBanner.setForeground(ThemePalette.TEAL_TEXT);
        JButton apptsBtn = UIHelper.secondaryButton("Manage All Appointments");
        apptsBtn.addActionListener(e -> shell.navigateTo("MANAGE_APPOINTMENTS"));
        JButton billingBtn = UIHelper.tealButton("Open Billing");
        billingBtn.addActionListener(e -> shell.navigateTo("BILLING"));
        rightActions.add(revenueBanner);
        rightActions.add(apptsBtn);
        rightActions.add(billingBtn);

        hdr.add(tblTitle, BorderLayout.WEST);
        hdr.add(rightActions, BorderLayout.EAST);

        String[] cols = {"Code", "Time", "Patient", "Doctor", "Department", "Reason", "Status"};
        todayTableModel = new DefaultTableModel(cols, 0);
        ModernTable todayTable = new ModernTable(todayTableModel);
        todayTable.attachStatusBadgeRenderer(6);

        todayCardPanel.add(hdr, BorderLayout.NORTH);
        todayCardPanel.add(ModernTable.wrapInScrollPane(todayTable), BorderLayout.CENTER);

        JPanel centerStack = new JPanel(new GridLayout(2, 1, 0, 16));
        centerStack.setOpaque(false);
        centerStack.add(chartsRow);
        centerStack.add(todayCardPanel);

        add(kpiGrid, BorderLayout.NORTH);
        add(centerStack, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        new SwingWorker<DashboardService.DashboardSummary, Void>() {
            @Override
            protected DashboardService.DashboardSummary doInBackground() throws Exception {
                return dashboardService.loadSystemSummary();
            }

            @Override
            protected void done() {
                try {
                    DashboardService.DashboardSummary s = get();
                    patientsCard.setValue(String.valueOf(s.totalPatients()));
                    doctorsCard.setValue(String.valueOf(s.totalDoctors()));
                    todayCard.setValue(String.valueOf(s.todayAppointments()));
                    pendingCard.setValue(String.valueOf(s.pendingAppointments() + s.confirmedAppointments()));
                    completedCard.setValue(String.valueOf(s.completedAppointments()));
                    revenueBanner.setText("Collected Revenue: " + DateTimeUtil.formatCurrency(s.totalRevenue()));

                    deptChart.setData(s.departmentStats());
                    Map<String, Integer> statusData = new LinkedHashMap<>();
                    for (AppointmentStatus st : AppointmentStatus.values()) {
                        statusData.put(st.getDisplayName(), s.statusStats().getOrDefault(st, 0));
                    }
                    statusChart.setData(statusData);

                    todayTableModel.setRowCount(0);
                    for (Appointment a : s.todaySchedule()) {
                        todayTableModel.addRow(new Object[]{
                                a.getBookingCode(),
                                DateTimeUtil.formatTime(a.getAppointmentTime()),
                                a.getPatientName(),
                                a.getDoctorName(),
                                a.getDoctorSpecialization(),
                                a.getReason(),
                                a.getStatus().name()
                        });
                    }
                } catch (Exception ex) {
                    UIHelper.showError(AdminOverviewPanel.this, "Failed to load admin overview: " + ex.getMessage());
                }
            }
        }.execute();
    }
}

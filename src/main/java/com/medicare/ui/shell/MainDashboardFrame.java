package com.medicare.ui.shell;

import com.medicare.model.User;
import com.medicare.model.enums.Role;
import com.medicare.service.AuthService;
import com.medicare.ui.admin.AdminOverviewPanel;
import com.medicare.ui.admin.ManageAppointmentsPanel;
import com.medicare.ui.admin.ManageDoctorsPanel;
import com.medicare.ui.admin.ManagePatientsPanel;
import com.medicare.ui.auth.LoginFrame;
import com.medicare.ui.billing.BillingPanel;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.SidebarButton;
import com.medicare.ui.components.StatusBadge;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.doctor.DoctorAppointmentsPanel;
import com.medicare.ui.doctor.DoctorAvailabilityPanel;
import com.medicare.ui.doctor.DoctorDashboardPanel;
import com.medicare.ui.patient.BookAppointmentPanel;
import com.medicare.ui.patient.PatientDashboardPanel;
import com.medicare.ui.patient.PatientHistoryPanel;
import com.medicare.ui.patient.PatientProfilePanel;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Main Healthcare SaaS Desktop Shell with role-based sidebar navigation,
 * live multithreaded header clock, and CardLayout workspace switching.
 */
public class MainDashboardFrame extends JFrame {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy · hh:mm:ss a");

    private final User currentUser;
    private final AuthService authService = new AuthService();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel workspacePanel = new JPanel(cardLayout);
    private final Map<String, SidebarButton> navButtons = new LinkedHashMap<>();
    private final Map<String, JPanel> views = new LinkedHashMap<>();
    private final JLabel headerTitleLabel = new JLabel("Dashboard");
    private final JLabel headerSubtitleLabel = new JLabel();
    private final JLabel liveClockLabel = new JLabel();
    private final ScheduledExecutorService clockExecutor;
    private String activeViewKey;

    public MainDashboardFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("MEDICARE — " + currentUser.getDisplayName() + " (" + currentUser.getRole().getDisplayName() + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemePalette.CANVAS_BG);

        JPanel sidebar = buildSidebar();
        JPanel rightColumn = new JPanel(new BorderLayout());
        rightColumn.setBackground(ThemePalette.CANVAS_BG);

        JPanel topHeader = buildHeaderBar();
        workspacePanel.setBackground(ThemePalette.CANVAS_BG);
        workspacePanel.setBorder(BorderFactory.createEmptyBorder(20, 24, 22, 24));

        rightColumn.add(topHeader, BorderLayout.NORTH);
        rightColumn.add(workspacePanel, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(rightColumn, BorderLayout.CENTER);
        setContentPane(root);

        registerRoleModules(sidebar);
        navigateTo("DASHBOARD");

        // Daemon thread updating live system clock in header
        clockExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "medicare-clock");
            t.setDaemon(true);
            return t;
        });
        clockExecutor.scheduleAtFixedRate(() -> SwingUtilities.invokeLater(() ->
                liveClockLabel.setText(LocalDateTime.now().format(CLOCK_FMT))), 0, 1, TimeUnit.SECONDS);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdownResources();
            }
        });
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(256, getHeight()));
        sidebar.setBackground(ThemePalette.SURFACE_WHITE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, ThemePalette.BORDER_LIGHT));

        // Brand Header
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 16));
        brandPanel.setBackground(ThemePalette.SURFACE_WHITE);
        brandPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER_LIGHT));

        JPanel crossLogo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemePalette.PRIMARY_BLUE);
                g2.fillRoundRect(0, 0, 34, 34, 9, 9);
                g2.setColor(Color.WHITE);
                g2.fillRect(14, 7, 6, 20);
                g2.fillRect(7, 14, 20, 6);
                g2.dispose();
            }
        };
        crossLogo.setOpaque(false);
        crossLogo.setPreferredSize(new Dimension(34, 34));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("MEDICARE");
        name.setFont(UIFonts.CARD_TITLE);
        name.setForeground(ThemePalette.PRIMARY_BLUE);
        JLabel sub = new JLabel("Smart Healthcare");
        sub.setFont(UIFonts.SMALL);
        sub.setForeground(ThemePalette.TEXT_MUTED);
        brandText.add(name);
        brandText.add(sub);

        brandPanel.add(crossLogo);
        brandPanel.add(brandText);

        // Navigation Container
        JPanel navList = new JPanel();
        navList.setName("navList");
        navList.setBackground(ThemePalette.SURFACE_WHITE);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));

        // Bottom User Card + Logout
        JPanel bottomArea = new JPanel(new BorderLayout(0, 10));
        bottomArea.setBackground(ThemePalette.SURFACE_WHITE);
        bottomArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));

        RoundedPanel userCard = new RoundedPanel(10, ThemePalette.CANVAS_BG, ThemePalette.BORDER_LIGHT);
        userCard.setLayout(new BoxLayout(userCard, BoxLayout.Y_AXIS));
        userCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel userNameLbl = new JLabel(currentUser.getDisplayName());
        userNameLbl.setFont(UIFonts.BODY_BOLD);
        userNameLbl.setForeground(ThemePalette.TEXT_PRIMARY);
        JLabel roleLbl = new JLabel(currentUser.getRole().getDisplayName() + " · @" + currentUser.getUsername());
        roleLbl.setFont(UIFonts.SMALL);
        roleLbl.setForeground(ThemePalette.TEXT_MUTED);
        userCard.add(userNameLbl);
        userCard.add(Box.createVerticalStrut(2));
        userCard.add(roleLbl);

        JButton logoutBtn = UIHelper.dangerButton("Sign Out");
        logoutBtn.addActionListener(e -> performLogout());

        bottomArea.add(userCard, BorderLayout.CENTER);
        bottomArea.add(logoutBtn, BorderLayout.SOUTH);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(bottomArea, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ThemePalette.SURFACE_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(12, 24, 12, 24)
        ));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        headerTitleLabel.setFont(UIFonts.PAGE_TITLE);
        headerTitleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        headerSubtitleLabel.setText(currentUser.getDashboardSubtitle());
        headerSubtitleLabel.setFont(UIFonts.SMALL);
        headerSubtitleLabel.setForeground(ThemePalette.TEXT_MUTED);
        left.add(headerTitleLabel);
        left.add(Box.createVerticalStrut(2));
        left.add(headerSubtitleLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        liveClockLabel.setFont(UIFonts.SMALL_BOLD);
        liveClockLabel.setForeground(ThemePalette.TEXT_SECONDARY);

        StatusBadge roleBadge = new StatusBadge(currentUser.getRole().getDisplayName());
        JButton refreshBtn = UIHelper.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshActiveView());

        right.add(liveClockLabel);
        right.add(roleBadge);
        right.add(refreshBtn);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void registerRoleModules(JPanel sidebar) {
        JPanel navList = (JPanel) sidebar.getComponent(1);
        Role role = currentUser.getRole();

        if (role == Role.ADMIN) {
            addModule(navList, "DASHBOARD", "Overview & Analytics", "■", new AdminOverviewPanel(this));
            addModule(navList, "MANAGE_DOCTORS", "Manage Doctors", "+", new ManageDoctorsPanel());
            addModule(navList, "MANAGE_PATIENTS", "Manage Patients", "○", new ManagePatientsPanel());
            addModule(navList, "MANAGE_APPOINTMENTS", "Appointments", "▪", new ManageAppointmentsPanel());
            addModule(navList, "BILLING", "Billing & Invoices", "₹", new BillingPanel());
        } else if (role == Role.DOCTOR) {
            addModule(navList, "DASHBOARD", "Doctor Dashboard", "■", new DoctorDashboardPanel(this));
            addModule(navList, "DOCTOR_APPOINTMENTS", "My Appointments", "▪", new DoctorAppointmentsPanel());
            addModule(navList, "DOCTOR_AVAILABILITY", "Manage Availability", "◷", new DoctorAvailabilityPanel());
            addModule(navList, "BILLING", "Bills & Invoices", "₹", new BillingPanel());
        } else {
            addModule(navList, "DASHBOARD", "Patient Dashboard", "■", new PatientDashboardPanel(this));
            addModule(navList, "BOOK_APPOINTMENT", "Book Appointment", "+", new BookAppointmentPanel(this));
            addModule(navList, "MY_APPOINTMENTS", "History & Records", "▪", new PatientHistoryPanel());
            addModule(navList, "MY_BILLING", "Billing & Receipts", "₹", new BillingPanel());
            addModule(navList, "MY_PROFILE", "My Profile", "○", new PatientProfilePanel());
        }
    }

    private void addModule(JPanel navList, String key, String label, String glyph, JPanel panel) {
        SidebarButton btn = new SidebarButton(label, glyph);
        btn.addActionListener(e -> navigateTo(key));
        navList.add(btn);
        navList.add(Box.createVerticalStrut(6));
        navButtons.put(key, btn);
        views.put(key, panel);
        workspacePanel.add(panel, key);
    }

    public void navigateTo(String key) {
        if (!views.containsKey(key)) {
            return;
        }
        activeViewKey = key;
        cardLayout.show(workspacePanel, key);
        navButtons.forEach((k, btn) -> btn.setSelectedState(k.equals(key)));
        SidebarButton activeBtn = navButtons.get(key);
        if (activeBtn != null) {
            headerTitleLabel.setText(activeBtn.getLabelText());
        }
        refreshActiveView();
    }

    public void refreshActiveView() {
        if (activeViewKey == null) {
            return;
        }
        JPanel activePanel = views.get(activeViewKey);
        if (activePanel instanceof RefreshableView refreshable) {
            refreshable.refreshData();
        }
    }

    private void performLogout() {
        if (UIHelper.confirmAction(this, "Are you sure you want to sign out of MEDICARE?")) {
            shutdownResources();
            authService.logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    private void shutdownResources() {
        if (clockExecutor != null && !clockExecutor.isShutdown()) {
            clockExecutor.shutdownNow();
        }
    }
}

package com.medicare.ui.auth;

import com.medicare.exception.MedicareException;
import com.medicare.model.User;
import com.medicare.service.AuthService;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.shell.MainDashboardFrame;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/**
 * Modern split-screen Healthcare SaaS Login Frame.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final JTextField identifierField;
    private final JPasswordField passwordField;
    private final JButton loginButton;
    private final JLabel statusLabel;

    public LoginFrame() {
        setTitle("MEDICARE - Smart Healthcare Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1040, 640);
        setMinimumSize(new Dimension(960, 580));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(ThemePalette.CANVAS_BG);

        // Left Brand Hero Panel
        JPanel heroPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(13, 71, 161),
                        getWidth(), getHeight(), new Color(13, 148, 136)
                );
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Subtle geometric background accents
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(getWidth() - 180, -60, 260, 260);
                g2.fillOval(-70, getHeight() - 190, 260, 260);

                // Clean medical cross badge
                g2.setColor(new Color(255, 255, 255, 36));
                g2.fillRoundRect(44, 48, 56, 56, 14, 14);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(68, 58, 8, 36, 4, 4);
                g2.fillRoundRect(54, 72, 36, 8, 4, 4);
                g2.dispose();
            }
        };
        heroPanel.setLayout(new BorderLayout());
        heroPanel.setBorder(BorderFactory.createEmptyBorder(125, 44, 40, 44));

        JPanel heroContent = new JPanel(new GridBagLayout());
        heroContent.setOpaque(false);
        GridBagConstraints hg = new GridBagConstraints();
        hg.gridx = 0;
        hg.fill = GridBagConstraints.HORIZONTAL;
        hg.weightx = 1.0;
        hg.anchor = GridBagConstraints.NORTHWEST;

        JLabel brandTitle = new JLabel("MEDICARE");
        brandTitle.setFont(UIFonts.HERO_TITLE);
        brandTitle.setForeground(Color.WHITE);

        JLabel brandSub = new JLabel("Smart Healthcare Management System");
        brandSub.setFont(UIFonts.CARD_TITLE);
        brandSub.setForeground(new Color(219, 234, 254));

        JLabel desc = new JLabel("<html><div style='line-height:1.5;'>"
                + "Unified clinical operations platform connecting patients, doctors, scheduling, "
                + "electronic records, and automated billing in one intuitive desktop portal."
                + "</div></html>");
        desc.setFont(UIFonts.BODY);
        desc.setForeground(new Color(240, 249, 255));

        int hr = 0;
        hg.gridy = hr++;
        hg.insets = new Insets(0, 0, 4, 0);
        heroContent.add(brandTitle, hg);

        hg.gridy = hr++;
        hg.insets = new Insets(0, 0, 20, 0);
        heroContent.add(brandSub, hg);

        hg.gridy = hr++;
        hg.insets = new Insets(0, 0, 24, 0);
        heroContent.add(desc, hg);

        hg.insets = new Insets(0, 0, 10, 0);
        hg.gridy = hr++;
        heroContent.add(heroFeature("•  Role-Based Portals (Patient, Doctor, Admin)"), hg);
        hg.gridy = hr++;
        heroContent.add(heroFeature("•  Live Slot Calendar & Conflict-Free Booking"), hg);
        hg.gridy = hr++;
        heroContent.add(heroFeature("•  Instant Tax Invoices, Receipts & Printing"), hg);
        hg.gridy = hr++;
        hg.weighty = 1.0;
        heroContent.add(heroFeature("•  PBKDF2 Password Hashing & JDBC Security"), hg);

        JLabel academicFooter = new JLabel("<html>AIT Chikkamagaluru · VTU 3rd Sem ISE Java Micro-Project<br>"
                + "Academic Demonstration System (Synthetic Demo Data)</html>");
        academicFooter.setFont(UIFonts.SMALL);
        academicFooter.setForeground(new Color(204, 251, 241));

        heroPanel.add(heroContent, BorderLayout.CENTER);
        heroPanel.add(academicFooter, BorderLayout.SOUTH);

        // Right Auth Form Panel
        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setBackground(ThemePalette.CANVAS_BG);
        rightWrapper.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));

        RoundedPanel authCard = new RoundedPanel(16, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        authCard.setLayout(new GridBagLayout());
        authCard.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel loginHeader = new JLabel("Welcome back");
        loginHeader.setFont(UIFonts.PAGE_TITLE);
        loginHeader.setForeground(ThemePalette.TEXT_PRIMARY);

        JLabel loginHint = new JLabel("Sign in with your MEDICARE username or email");
        loginHint.setFont(UIFonts.SUBTITLE);
        loginHint.setForeground(ThemePalette.TEXT_MUTED);

        identifierField = UIHelper.styledTextField("e.g. admin or dr.ananya@medicare.in");
        passwordField = UIHelper.styledPasswordField("Enter your password");

        loginButton = UIHelper.primaryButton("Sign In to MEDICARE");
        loginButton.setPreferredSize(new Dimension(260, 40));

        statusLabel = new JLabel(" ");
        statusLabel.setFont(UIFonts.SMALL);
        statusLabel.setForeground(ThemePalette.DANGER_TEXT);

        JButton registerBtn = UIHelper.secondaryButton("New Patient? Create Account");
        registerBtn.setPreferredSize(new Dimension(260, 38));

        // Quick Demo Fill Buttons for Seamless Academic Evaluation
        JPanel demoBar = new JPanel(new GridLayout(1, 3, 6, 0));
        demoBar.setOpaque(false);
        JButton demoAdmin = quickDemoButton("Demo Admin", "admin", "Admin@123");
        JButton demoDoc = quickDemoButton("Demo Doctor", "dr.ananya", "Doctor@123");
        JButton demoPat = quickDemoButton("Demo Patient", "arjun.rao", "Patient@123");
        demoBar.add(demoAdmin);
        demoBar.add(demoDoc);
        demoBar.add(demoPat);

        int row = 0;
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        authCard.add(loginHeader, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 20, 0);
        authCard.add(loginHint, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 6, 0);
        authCard.add(UIHelper.fieldLabel("Username or Email"), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 14, 0);
        authCard.add(identifierField, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 6, 0);
        authCard.add(UIHelper.fieldLabel("Password"), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        authCard.add(passwordField, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 12, 0);
        authCard.add(statusLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        authCard.add(loginButton, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 18, 0);
        authCard.add(registerBtn, gbc);

        JLabel demoHint = new JLabel("Quick Demo Credentials:");
        demoHint.setFont(UIFonts.SMALL_BOLD);
        demoHint.setForeground(ThemePalette.TEXT_MUTED);
        gbc.gridy = row++;
        gbc.insets = new Insets(4, 0, 6, 0);
        authCard.add(demoHint, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 0, 0);
        authCard.add(demoBar, gbc);

        GridBagConstraints wrapGbc = new GridBagConstraints();
        wrapGbc.fill = GridBagConstraints.HORIZONTAL;
        wrapGbc.weightx = 1.0;
        rightWrapper.add(authCard, wrapGbc);

        root.add(heroPanel);
        root.add(rightWrapper);
        setContentPane(root);

        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> performLogin());
        registerBtn.addActionListener(e -> {
            RegisterDialog dialog = new RegisterDialog(this, registeredUsername -> {
                identifierField.setText(registeredUsername);
                passwordField.setText("");
                passwordField.requestFocusInWindow();
                statusLabel.setForeground(ThemePalette.TEAL_TEXT);
                statusLabel.setText("Registration complete! Sign in with your new account.");
            });
            dialog.setVisible(true);
        });
    }

    private JLabel heroFeature(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIFonts.BODY_BOLD);
        lbl.setForeground(Color.WHITE);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        return lbl;
    }

    private JButton quickDemoButton(String label, String username, String pass) {
        JButton btn = new JButton(label);
        btn.setFont(UIFonts.SMALL_BOLD);
        btn.setBackground(ThemePalette.SURFACE_TINT);
        btn.setForeground(ThemePalette.PRIMARY_BLUE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        btn.addActionListener(e -> {
            identifierField.setText(username);
            passwordField.setText(pass);
            statusLabel.setText(" ");
        });
        return btn;
    }

    private void performLogin() {
        String id = identifierField.getText();
        String pass = new String(passwordField.getPassword());

        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");
        statusLabel.setForeground(ThemePalette.TEXT_MUTED);
        statusLabel.setText("Verifying credentials securely...");

        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() throws Exception {
                return authService.login(id, pass);
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Sign In to MEDICARE");
                try {
                    User user = get();
                    dispose();
                    MainDashboardFrame shell = new MainDashboardFrame(user);
                    shell.setVisible(true);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof MedicareException)
                            ? cause.getMessage()
                            : "Database connection failed: " + cause.getMessage();
                    statusLabel.setForeground(ThemePalette.DANGER_TEXT);
                    statusLabel.setText(msg);
                }
            }
        }.execute();
    }
}

package com.medicare.ui.auth;

import com.medicare.exception.MedicareException;
import com.medicare.model.Patient;
import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import com.medicare.service.AuthService;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/**
 * Modal registration dialog for onboarding new Patients with validated fields.
 */
public class RegisterDialog extends JDialog {

    private final AuthService authService = new AuthService();

    private final JTextField fullNameField = UIHelper.styledTextField("Full legal name");
    private final JTextField usernameField = UIHelper.styledTextField("4-30 chars (letters/digits)");
    private final JTextField emailField = UIHelper.styledTextField("example@medicare.in");
    private final JPasswordField passwordField = UIHelper.styledPasswordField("Min 6 chars + digit");
    private final JPasswordField confirmField = UIHelper.styledPasswordField("Re-enter password");
    private final JTextField dobField = UIHelper.styledTextField("YYYY-MM-DD (e.g. 2003-08-15)");
    private final JComboBox<Gender> genderBox = UIHelper.styledComboBox(Gender.values());
    private final JComboBox<BloodGroup> bloodGroupBox = UIHelper.styledComboBox(BloodGroup.values());
    private final JTextField phoneField = UIHelper.styledTextField("10-digit mobile number");
    private final JTextField addressField = UIHelper.styledTextField("City / Street address");
    private final JTextField emergencyField = UIHelper.styledTextField("Name & phone (optional)");
    private final JButton submitBtn = UIHelper.tealButton("Register Patient");

    public RegisterDialog(Frame owner, Consumer<String> onSuccessUsername) {
        super(owner, "Patient Registration - MEDICARE", true);
        setSize(600, 675);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(ThemePalette.SURFACE_WHITE);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ThemePalette.SURFACE_TINT);
        header.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        JLabel title = new JLabel("New Patient Registration");
        title.setFont(UIFonts.PAGE_TITLE);
        title.setForeground(ThemePalette.PRIMARY_BLUE);
        JLabel subtitle = new JLabel("Create your secure MEDICARE patient portal account");
        subtitle.setFont(UIFonts.SMALL);
        subtitle.setForeground(ThemePalette.TEXT_SECONDARY);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        addPair(form, gbc, r++, "Full Name *", fullNameField, "Username *", usernameField);
        addPair(form, gbc, r++, "Email Address *", emailField, "Mobile Phone *", phoneField);
        addPair(form, gbc, r++, "Password *", passwordField, "Confirm Password *", confirmField);
        addPair(form, gbc, r++, "Date of Birth (YYYY-MM-DD) *", dobField, "Gender *", genderBox);
        addPair(form, gbc, r++, "Blood Group *", bloodGroupBox, "Emergency Contact", emergencyField);

        gbc.gridx = 0;
        gbc.gridy = r * 2;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        form.add(UIHelper.fieldLabel("Residential Address *"), gbc);

        gbc.gridy = r * 2 + 1;
        form.add(addressField, gbc);

        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(ThemePalette.SURFACE_WHITE);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER_LIGHT));
        JButton cancelBtn = UIHelper.secondaryButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        submitBtn.setPreferredSize(new Dimension(170, 38));
        footer.add(cancelBtn);
        footer.add(submitBtn);

        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        submitBtn.addActionListener(e -> handleRegister(onSuccessUsername));
    }

    private void addPair(JPanel panel, GridBagConstraints gbc, int pairRow,
                         String label1, java.awt.Component comp1,
                         String label2, java.awt.Component comp2) {
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        gbc.gridy = pairRow * 2;
        gbc.gridx = 0;
        panel.add(UIHelper.fieldLabel(label1), gbc);
        gbc.gridx = 1;
        panel.add(UIHelper.fieldLabel(label2), gbc);

        gbc.gridy = pairRow * 2 + 1;
        gbc.gridx = 0;
        panel.add(comp1, gbc);
        gbc.gridx = 1;
        panel.add(comp2, gbc);
    }

    private void handleRegister(Consumer<String> onSuccessUsername) {
        String p1 = new String(passwordField.getPassword());
        String p2 = new String(confirmField.getPassword());
        if (!p1.equals(p2)) {
            UIHelper.showError(this, "Passwords do not match.");
            return;
        }
        LocalDate dob;
        try {
            dob = LocalDate.parse(dobField.getText().trim());
        } catch (DateTimeParseException ex) {
            UIHelper.showError(this, "Please enter Date of Birth in YYYY-MM-DD format (e.g., 2004-05-12).");
            return;
        }

        submitBtn.setEnabled(false);
        submitBtn.setText("Registering...");

        new SwingWorker<Patient, Void>() {
            @Override
            protected Patient doInBackground() throws Exception {
                return authService.registerPatient(
                        usernameField.getText(),
                        emailField.getText(),
                        p1,
                        fullNameField.getText(),
                        dob,
                        (Gender) genderBox.getSelectedItem(),
                        (BloodGroup) bloodGroupBox.getSelectedItem(),
                        phoneField.getText(),
                        addressField.getText(),
                        emergencyField.getText()
                );
            }

            @Override
            protected void done() {
                submitBtn.setEnabled(true);
                submitBtn.setText("Register Patient");
                try {
                    Patient saved = get();
                    UIHelper.showSuccess(RegisterDialog.this,
                            "Welcome, " + saved.getFullName() + "! Your patient account is ready.");
                    dispose();
                    if (onSuccessUsername != null) {
                        onSuccessUsername.accept(saved.getUsername());
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof MedicareException)
                            ? cause.getMessage()
                            : "Registration error: " + cause.getMessage();
                    UIHelper.showError(RegisterDialog.this, msg);
                }
            }
        }.execute();
    }
}

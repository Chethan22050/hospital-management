package com.medicare.ui.patient;

import com.medicare.exception.MedicareException;
import com.medicare.model.Patient;
import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import com.medicare.security.SessionContext;
import com.medicare.service.AuthService;
import com.medicare.service.PatientService;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/**
 * Patient profile management and password update screen.
 */
public class PatientProfilePanel extends JPanel implements RefreshableView {

    private final PatientService patientService = new PatientService();
    private final AuthService authService = new AuthService();

    private final JTextField fullNameField = UIHelper.styledTextField("");
    private final JTextField emailField = UIHelper.styledTextField("");
    private final JTextField phoneField = UIHelper.styledTextField("");
    private final JTextField dobField = UIHelper.styledTextField("YYYY-MM-DD");
    private final JComboBox<Gender> genderBox = UIHelper.styledComboBox(Gender.values());
    private final JComboBox<BloodGroup> bloodGroupBox = UIHelper.styledComboBox(BloodGroup.values());
    private final JTextField addressField = UIHelper.styledTextField("");
    private final JTextField emergencyField = UIHelper.styledTextField("");

    private final JPasswordField currentPassField = UIHelper.styledPasswordField("Current password");
    private final JPasswordField newPassField = UIHelper.styledPasswordField("New password");
    private final JPasswordField confirmPassField = UIHelper.styledPasswordField("Confirm new password");

    public PatientProfilePanel() {
        setLayout(new GridLayout(1, 2, 18, 0));
        setBackground(ThemePalette.CANVAS_BG);

        // Left: Personal Details Card
        RoundedPanel profileCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        profileCard.setLayout(new BorderLayout(0, 12));
        profileCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JLabel title1 = new JLabel("Personal & Medical Profile");
        title1.setFont(UIFonts.CARD_TITLE);
        title1.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int r = 0;
        addField(form, gbc, r++, "Full Name *", fullNameField);
        addField(form, gbc, r++, "Email Address *", emailField);
        addField(form, gbc, r++, "Mobile Phone *", phoneField);
        addField(form, gbc, r++, "Date of Birth (YYYY-MM-DD) *", dobField);
        addField(form, gbc, r++, "Gender *", genderBox);
        addField(form, gbc, r++, "Blood Group *", bloodGroupBox);
        addField(form, gbc, r++, "Residential Address *", addressField);
        addField(form, gbc, r++, "Emergency Contact", emergencyField);

        JButton saveBtn = UIHelper.tealButton("Save Profile Changes");
        saveBtn.addActionListener(e -> saveProfile());

        profileCard.add(title1, BorderLayout.NORTH);
        profileCard.add(form, BorderLayout.CENTER);
        profileCard.add(saveBtn, BorderLayout.SOUTH);

        // Right: Security / Change Password Card
        RoundedPanel securityCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        securityCard.setLayout(new BorderLayout(0, 12));
        securityCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JLabel title2 = new JLabel("Account Security & Password");
        title2.setFont(UIFonts.CARD_TITLE);
        title2.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel secForm = new JPanel(new GridBagLayout());
        secForm.setOpaque(false);
        GridBagConstraints sg = new GridBagConstraints();
        sg.gridx = 0;
        sg.fill = GridBagConstraints.HORIZONTAL;
        sg.weightx = 1.0;

        int sr = 0;
        sg.gridy = sr++;
        sg.insets = new Insets(4, 0, 4, 0);
        secForm.add(UIHelper.fieldLabel("Current Password *"), sg);
        sg.gridy = sr++;
        sg.insets = new Insets(0, 0, 12, 0);
        secForm.add(currentPassField, sg);

        sg.gridy = sr++;
        sg.insets = new Insets(0, 0, 4, 0);
        secForm.add(UIHelper.fieldLabel("New Password (min 6 chars + digit) *"), sg);
        sg.gridy = sr++;
        sg.insets = new Insets(0, 0, 12, 0);
        secForm.add(newPassField, sg);

        sg.gridy = sr++;
        sg.insets = new Insets(0, 0, 4, 0);
        secForm.add(UIHelper.fieldLabel("Confirm New Password *"), sg);
        sg.gridy = sr++;
        sg.insets = new Insets(0, 0, 16, 0);
        secForm.add(confirmPassField, sg);

        JLabel infoNote = new JLabel("<html><div style='color:#64748B;'>Passwords are hashed using PBKDF2WithHmacSHA256 "
                + "with a unique random salt before database storage.</div></html>");
        infoNote.setFont(UIFonts.SMALL);
        sg.gridy = sr;
        sg.insets = new Insets(4, 0, 0, 0);
        secForm.add(infoNote, sg);

        JButton passBtn = UIHelper.primaryButton("Update Password");
        passBtn.addActionListener(e -> updatePassword());

        JPanel secTopWrap = new JPanel(new BorderLayout());
        secTopWrap.setOpaque(false);
        secTopWrap.add(secForm, BorderLayout.NORTH);

        securityCard.add(title2, BorderLayout.NORTH);
        securityCard.add(secTopWrap, BorderLayout.CENTER);
        securityCard.add(passBtn, BorderLayout.SOUTH);

        add(profileCard);
        add(securityCard);
    }

    private void addField(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        panel.add(UIHelper.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }

    @Override
    public void refreshData() {
        if (!(SessionContext.getCurrentUser() instanceof Patient sessionPatient)) {
            return;
        }
        new SwingWorker<Patient, Void>() {
            @Override
            protected Patient doInBackground() throws Exception {
                return patientService.getPatientById(sessionPatient.getPatientId());
            }

            @Override
            protected void done() {
                try {
                    Patient p = get();
                    fullNameField.setText(p.getFullName());
                    emailField.setText(p.getEmail());
                    phoneField.setText(p.getPhone());
                    dobField.setText(p.getDateOfBirth() != null ? p.getDateOfBirth().toString() : "");
                    genderBox.setSelectedItem(p.getGender());
                    bloodGroupBox.setSelectedItem(p.getBloodGroup());
                    addressField.setText(p.getAddress());
                    emergencyField.setText(p.getEmergencyContact() != null ? p.getEmergencyContact() : "");
                } catch (Exception ex) {
                    UIHelper.showError(PatientProfilePanel.this, "Unable to load profile: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void saveProfile() {
        if (!(SessionContext.getCurrentUser() instanceof Patient patient)) {
            return;
        }
        LocalDate dob;
        try {
            dob = LocalDate.parse(dobField.getText().trim());
        } catch (DateTimeParseException ex) {
            UIHelper.showError(this, "Date of Birth must be YYYY-MM-DD.");
            return;
        }

        patient.setFullName(fullNameField.getText());
        patient.setEmail(emailField.getText());
        patient.setPhone(phoneField.getText());
        patient.setDateOfBirth(dob);
        patient.setGender((Gender) genderBox.getSelectedItem());
        patient.setBloodGroup((BloodGroup) bloodGroupBox.getSelectedItem());
        patient.setAddress(addressField.getText());
        patient.setEmergencyContact(emergencyField.getText());

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                patientService.updatePatientProfile(patient);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UIHelper.showSuccess(PatientProfilePanel.this, "Profile updated successfully!");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof MedicareException) ? cause.getMessage() : "Update failed: " + cause.getMessage();
                    UIHelper.showError(PatientProfilePanel.this, msg);
                }
            }
        }.execute();
    }

    private void updatePassword() {
        if (!(SessionContext.getCurrentUser() instanceof Patient patient)) {
            return;
        }
        String current = new String(currentPassField.getPassword());
        String next = new String(newPassField.getPassword());
        String confirm = new String(confirmPassField.getPassword());
        if (!next.equals(confirm)) {
            UIHelper.showError(this, "New password and confirmation do not match.");
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                authService.changePassword(patient.getUserId(), current, next);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    currentPassField.setText("");
                    newPassField.setText("");
                    confirmPassField.setText("");
                    UIHelper.showSuccess(PatientProfilePanel.this, "Password changed successfully!");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UIHelper.showError(PatientProfilePanel.this, cause.getMessage());
                }
            }
        }.execute();
    }
}

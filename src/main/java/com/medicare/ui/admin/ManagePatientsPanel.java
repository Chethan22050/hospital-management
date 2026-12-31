package com.medicare.ui.admin;

import com.medicare.exception.MedicareException;
import com.medicare.model.Patient;
import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import com.medicare.service.PatientService;
import com.medicare.ui.auth.RegisterDialog;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Admin CRUD management screen for registered Patients.
 */
public class ManagePatientsPanel extends JPanel implements RefreshableView {

    private final PatientService patientService = new PatientService();
    private final JTextField searchField = UIHelper.styledTextField("Search name, phone, email...");
    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private List<Patient> patients = new ArrayList<>();

    public ManagePatientsPanel() {
        setLayout(new BorderLayout());
        setBackground(ThemePalette.CANVAS_BG);

        RoundedPanel card = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JLabel title = new JLabel("Manage Registered Patients");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.addActionListener(e -> searchPatients());
        JButton searchBtn = UIHelper.secondaryButton("Search");
        searchBtn.addActionListener(e -> searchPatients());
        JButton addBtn = UIHelper.tealButton("+ Register Patient");
        addBtn.addActionListener(e -> {
            Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
            new RegisterDialog(owner, u -> refreshData()).setVisible(true);
        });
        JButton editBtn = UIHelper.primaryButton("Edit Selected");
        editBtn.addActionListener(e -> editSelectedPatient());
        JButton toggleBtn = UIHelper.dangerButton("Toggle Active");
        toggleBtn.addActionListener(e -> togglePatientActive());

        actions.add(searchField);
        actions.add(searchBtn);
        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(toggleBtn);

        toolbar.add(title, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        String[] cols = {"ID", "Full Name", "Age / Gender", "Blood", "Phone", "Email", "Address", "Status"};
        tableModel = new DefaultTableModel(cols, 0);
        table = new ModernTable(tableModel);
        table.attachStatusBadgeRenderer(7);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        searchField.setText("");
        searchPatients();
    }

    private void searchPatients() {
        String q = searchField.getText();
        new SwingWorker<List<Patient>, Void>() {
            @Override
            protected List<Patient> doInBackground() throws Exception {
                return (q == null || q.isBlank()) ? patientService.getAllPatients() : patientService.searchPatients(q);
            }

            @Override
            protected void done() {
                try {
                    patients = get();
                    tableModel.setRowCount(0);
                    for (Patient p : patients) {
                        tableModel.addRow(new Object[]{
                                p.getPatientId(),
                                p.getFullName(),
                                p.getAge() + " / " + p.getGender(),
                                p.getBloodGroup(),
                                p.getPhone(),
                                p.getEmail(),
                                p.getAddress(),
                                p.isActive() ? "ACTIVE" : "INACTIVE"
                        });
                    }
                } catch (Exception ex) {
                    UIHelper.showError(ManagePatientsPanel.this, "Failed to load patients: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private Patient getSelectedPatient() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIHelper.showError(this, "Select a patient row first.");
            return null;
        }
        return patients.get(table.convertRowIndexToModel(row));
    }

    private void togglePatientActive() {
        Patient p = getSelectedPatient();
        if (p == null) return;
        boolean next = !p.isActive();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                patientService.setPatientActive(p.getPatientId(), next);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshData();
                } catch (Exception ex) {
                    UIHelper.showError(ManagePatientsPanel.this, ex.getMessage());
                }
            }
        }.execute();
    }

    private void editSelectedPatient() {
        Patient p = getSelectedPatient();
        if (p == null) return;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Edit Patient - " + p.getFullName(), true);
        dlg.setSize(480, 480);
        dlg.setLocationRelativeTo(owner);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameFld = UIHelper.styledTextField("");
        JTextField emailFld = UIHelper.styledTextField("");
        JTextField phoneFld = UIHelper.styledTextField("");
        JTextField dobFld = UIHelper.styledTextField("YYYY-MM-DD");
        JComboBox<Gender> genderBox = UIHelper.styledComboBox(Gender.values());
        JComboBox<BloodGroup> bgBox = UIHelper.styledComboBox(BloodGroup.values());
        JTextField addrFld = UIHelper.styledTextField("");
        JTextField emergFld = UIHelper.styledTextField("");

        nameFld.setText(p.getFullName());
        emailFld.setText(p.getEmail());
        phoneFld.setText(p.getPhone());
        dobFld.setText(p.getDateOfBirth().toString());
        genderBox.setSelectedItem(p.getGender());
        bgBox.setSelectedItem(p.getBloodGroup());
        addrFld.setText(p.getAddress());
        emergFld.setText(p.getEmergencyContact() != null ? p.getEmergencyContact() : "");

        int r = 0;
        addField(form, gbc, r++, "Full Name", nameFld);
        addField(form, gbc, r++, "Email", emailFld);
        addField(form, gbc, r++, "Phone", phoneFld);
        addField(form, gbc, r++, "DOB (YYYY-MM-DD)", dobFld);
        addField(form, gbc, r++, "Gender", genderBox);
        addField(form, gbc, r++, "Blood Group", bgBox);
        addField(form, gbc, r++, "Address", addrFld);
        addField(form, gbc, r++, "Emergency Contact", emergFld);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        JButton cancel = UIHelper.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = UIHelper.tealButton("Save Changes");
        footer.add(cancel);
        footer.add(save);

        save.addActionListener(e -> {
            try {
                p.setDateOfBirth(LocalDate.parse(dobFld.getText().trim()));
            } catch (DateTimeParseException ex) {
                UIHelper.showError(dlg, "Invalid DOB format (use YYYY-MM-DD).");
                return;
            }
            p.setFullName(nameFld.getText());
            p.setEmail(emailFld.getText());
            p.setPhone(phoneFld.getText());
            p.setGender((Gender) genderBox.getSelectedItem());
            p.setBloodGroup((BloodGroup) bgBox.getSelectedItem());
            p.setAddress(addrFld.getText());
            p.setEmergencyContact(emergFld.getText());

            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    patientService.updatePatientProfile(p);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        dlg.dispose();
                        refreshData();
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        UIHelper.showError(dlg, cause instanceof MedicareException ? cause.getMessage() : cause.getMessage());
                    }
                }
            }.execute();
        });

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
}

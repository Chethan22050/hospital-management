package com.medicare.ui.admin;

import com.medicare.exception.MedicareException;
import com.medicare.model.Doctor;
import com.medicare.service.DoctorService;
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
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Admin CRUD management screen for hospital Doctors.
 */
public class ManageDoctorsPanel extends JPanel implements RefreshableView {

    private final DoctorService doctorService = new DoctorService();
    private final JTextField searchField = UIHelper.styledTextField("Search name, specialization, phone...");
    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private List<Doctor> doctors = new ArrayList<>();

    public ManageDoctorsPanel() {
        setLayout(new BorderLayout());
        setBackground(ThemePalette.CANVAS_BG);

        RoundedPanel card = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JLabel title = new JLabel("Manage Hospital Doctors");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.addActionListener(e -> searchDoctors());
        JButton searchBtn = UIHelper.secondaryButton("Search");
        searchBtn.addActionListener(e -> searchDoctors());
        JButton addBtn = UIHelper.tealButton("+ Add Doctor");
        addBtn.addActionListener(e -> openDoctorDialog(null));
        JButton editBtn = UIHelper.primaryButton("Edit Selected");
        editBtn.addActionListener(e -> {
            Doctor doc = getSelectedDoctor();
            if (doc != null) openDoctorDialog(doc);
        });
        JButton toggleBtn = UIHelper.secondaryButton("Toggle Active");
        toggleBtn.addActionListener(e -> toggleActiveDoctor());

        actions.add(searchField);
        actions.add(searchBtn);
        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(toggleBtn);

        toolbar.add(title, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        String[] cols = {"ID", "Full Name", "Specialization", "Qualification", "Exp (Yrs)", "Fee", "Room", "Phone", "Status"};
        tableModel = new DefaultTableModel(cols, 0);
        table = new ModernTable(tableModel);
        table.attachStatusBadgeRenderer(8);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        searchField.setText("");
        searchDoctors();
    }

    private void searchDoctors() {
        String q = searchField.getText();
        new SwingWorker<List<Doctor>, Void>() {
            @Override
            protected List<Doctor> doInBackground() throws Exception {
                return (q == null || q.isBlank()) ? doctorService.getAllDoctors() : doctorService.searchDoctors(q);
            }

            @Override
            protected void done() {
                try {
                    doctors = get();
                    tableModel.setRowCount(0);
                    for (Doctor d : doctors) {
                        tableModel.addRow(new Object[]{
                                d.getDoctorId(),
                                d.getFullName(),
                                d.getSpecialization(),
                                d.getQualification(),
                                d.getExperienceYears(),
                                DateTimeUtil.formatCurrency(d.getConsultationFee()),
                                d.getRoomNumber(),
                                d.getPhone(),
                                (d.isActive() && d.isAvailable()) ? "AVAILABLE" : "INACTIVE"
                        });
                    }
                } catch (Exception ex) {
                    UIHelper.showError(ManageDoctorsPanel.this, "Failed to load doctors: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private Doctor getSelectedDoctor() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIHelper.showError(this, "Please select a doctor row first.");
            return null;
        }
        return doctors.get(table.convertRowIndexToModel(row));
    }

    private void toggleActiveDoctor() {
        Doctor doc = getSelectedDoctor();
        if (doc == null) return;
        boolean next = !doc.isActive();
        doc.setActive(next);
        doc.setAvailable(next);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                doctorService.updateDoctor(doc);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshData();
                } catch (Exception ex) {
                    UIHelper.showError(ManageDoctorsPanel.this, ex.getMessage());
                }
            }
        }.execute();
    }

    private void openDoctorDialog(Doctor existing) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, existing == null ? "Add New Doctor" : "Edit Doctor", true);
        dlg.setSize(520, 540);
        dlg.setLocationRelativeTo(owner);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField usernameFld = UIHelper.styledTextField("dr.firstname");
        JPasswordField passFld = UIHelper.styledPasswordField("Initial password (e.g. Doctor@123)");
        JTextField emailFld = UIHelper.styledTextField("doctor@medicare.in");
        JTextField nameFld = UIHelper.styledTextField("Dr. Full Name");
        JTextField specFld = UIHelper.styledTextField("e.g. Cardiology, Dermatology");
        JTextField qualFld = UIHelper.styledTextField("e.g. MBBS, MD");
        JTextField expFld = UIHelper.styledTextField("Years");
        JTextField phoneFld = UIHelper.styledTextField("10-digit mobile");
        JTextField feeFld = UIHelper.styledTextField("e.g. 600.00");
        JTextField roomFld = UIHelper.styledTextField("e.g. OPD-104");
        JCheckBox availBox = new JCheckBox("Available for Bookings", true);
        availBox.setOpaque(false);

        if (existing != null) {
            usernameFld.setText(existing.getUsername());
            usernameFld.setEnabled(false);
            passFld.setEnabled(false);
            emailFld.setText(existing.getEmail());
            nameFld.setText(existing.getFullName());
            specFld.setText(existing.getSpecialization());
            qualFld.setText(existing.getQualification());
            expFld.setText(String.valueOf(existing.getExperienceYears()));
            phoneFld.setText(existing.getPhone());
            feeFld.setText(existing.getConsultationFee().toPlainString());
            roomFld.setText(existing.getRoomNumber());
            availBox.setSelected(existing.isAvailable());
        }

        int r = 0;
        addPair(form, gbc, r++, "Full Name *", nameFld, "Specialization *", specFld);
        addPair(form, gbc, r++, "Username *", usernameFld, "Email *", emailFld);
        addPair(form, gbc, r++, "Qualification *", qualFld, "Experience (Years) *", expFld);
        addPair(form, gbc, r++, "Phone *", phoneFld, "Consultation Fee (INR) *", feeFld);
        addPair(form, gbc, r++, "OPD Room", roomFld, existing == null ? "Initial Password *" : "Status",
                existing == null ? passFld : availBox);
        if (existing == null) {
            gbc.gridx = 0;
            gbc.gridy = r * 2;
            gbc.gridwidth = 2;
            form.add(availBox, gbc);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        JButton cancel = UIHelper.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = UIHelper.tealButton(existing == null ? "Create Doctor" : "Save Changes");
        footer.add(cancel);
        footer.add(save);

        save.addActionListener(e -> {
            int exp;
            BigDecimal fee;
            try {
                exp = Integer.parseInt(expFld.getText().trim());
                fee = new BigDecimal(feeFld.getText().trim());
            } catch (NumberFormatException ex) {
                UIHelper.showError(dlg, "Experience must be an integer and Consultation Fee must be numeric.");
                return;
            }
            Doctor target = existing != null ? existing : new Doctor();
            target.setUsername(usernameFld.getText());
            target.setEmail(emailFld.getText());
            target.setFullName(nameFld.getText());
            target.setSpecialization(specFld.getText());
            target.setQualification(qualFld.getText());
            target.setExperienceYears(exp);
            target.setPhone(phoneFld.getText());
            target.setConsultationFee(fee);
            target.setRoomNumber(roomFld.getText().trim());
            target.setAvailable(availBox.isSelected());

            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    if (existing == null) {
                        doctorService.createDoctor(target, new String(passFld.getPassword()));
                    } else {
                        doctorService.updateDoctor(target);
                    }
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        dlg.dispose();
                        UIHelper.showSuccess(ManageDoctorsPanel.this,
                                existing == null ? "Doctor created with default Mon-Sat schedule." : "Doctor updated.");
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

    private void addPair(JPanel panel, GridBagConstraints gbc, int pairRow,
                         String l1, java.awt.Component c1, String l2, java.awt.Component c2) {
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        gbc.gridy = pairRow * 2;
        gbc.gridx = 0;
        panel.add(UIHelper.fieldLabel(l1), gbc);
        gbc.gridx = 1;
        panel.add(UIHelper.fieldLabel(l2), gbc);
        gbc.gridy = pairRow * 2 + 1;
        gbc.gridx = 0;
        panel.add(c1, gbc);
        gbc.gridx = 1;
        panel.add(c2, gbc);
    }
}

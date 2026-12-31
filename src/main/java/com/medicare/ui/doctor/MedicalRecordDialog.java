package com.medicare.ui.doctor;

import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.MedicalRecord;
import com.medicare.model.Patient;
import com.medicare.service.MedicalRecordService;
import com.medicare.service.PatientService;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/**
 * Dialog enabling doctors to inspect patient clinical summary and enter/update diagnosis & prescription.
 */
public class MedicalRecordDialog extends JDialog {

    private final MedicalRecordService recordService = new MedicalRecordService();
    private final PatientService patientService = new PatientService();
    private final Appointment appointment;
    private final Runnable onSaved;

    private final JLabel patientBanner = new JLabel("Loading patient profile...");
    private final JTextField diagnosisField = UIHelper.styledTextField("Primary diagnosis");
    private final JTextArea symptomsArea = new JTextArea(3, 28);
    private final JTextArea prescriptionArea = new JTextArea(4, 28);
    private final JTextField followUpField = UIHelper.styledTextField("Optional YYYY-MM-DD");

    public MedicalRecordDialog(Frame owner, Appointment appointment, Runnable onSaved) {
        super(owner, "Patient Appointment & Medical Record - " + appointment.getBookingCode(), true);
        this.appointment = appointment;
        this.onSaved = onSaved;
        setSize(580, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(ThemePalette.SURFACE_WHITE);

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setBackground(ThemePalette.SURFACE_TINT);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("Consultation Notes · " + appointment.getBookingCode());
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.PRIMARY_BLUE);
        patientBanner.setFont(UIFonts.SMALL);
        patientBanner.setForeground(ThemePalette.TEXT_SECONDARY);
        header.add(title, BorderLayout.NORTH);
        header.add(patientBanner, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        symptomsArea.setFont(UIFonts.BODY);
        symptomsArea.setLineWrap(true);
        symptomsArea.setWrapStyleWord(true);

        prescriptionArea.setFont(UIFonts.BODY);
        prescriptionArea.setLineWrap(true);
        prescriptionArea.setWrapStyleWord(true);

        int r = 0;
        gbc.gridy = r++;
        form.add(UIHelper.fieldLabel("Diagnosis *"), gbc);
        gbc.gridy = r++;
        form.add(diagnosisField, gbc);
        gbc.gridy = r++;
        form.add(UIHelper.fieldLabel("Observed Symptoms / Chief Complaint"), gbc);
        gbc.gridy = r++;
        form.add(new JScrollPane(symptomsArea), gbc);
        gbc.gridy = r++;
        form.add(UIHelper.fieldLabel("Prescription & Clinical Advice *"), gbc);
        gbc.gridy = r++;
        form.add(new JScrollPane(prescriptionArea), gbc);
        gbc.gridy = r++;
        form.add(UIHelper.fieldLabel("Follow-up Date (YYYY-MM-DD, optional)"), gbc);
        gbc.gridy = r;
        form.add(followUpField, gbc);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        JButton closeBtn = UIHelper.secondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());
        JButton saveBtn = UIHelper.tealButton("Save Consultation & Complete");
        saveBtn.addActionListener(e -> saveRecord());
        footer.add(closeBtn);
        footer.add(saveBtn);

        add(header, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        loadExistingData();
    }

    private void loadExistingData() {
        new SwingWorker<RecordPayload, Void>() {
            @Override
            protected RecordPayload doInBackground() throws Exception {
                Patient pat = patientService.getPatientById(appointment.getPatientId());
                Optional<MedicalRecord> rec = recordService.getByAppointmentId(appointment.getAppointmentId());
                return new RecordPayload(pat, rec.orElse(null));
            }

            @Override
            protected void done() {
                try {
                    RecordPayload data = get();
                    Patient p = data.patient();
                    patientBanner.setText(String.format(
                            "Patient: %s | Age: %d | %s | Blood: %s | Reason: %s | Date: %s",
                            p.getFullName(), p.getAge(), p.getGender(), p.getBloodGroup(),
                            appointment.getReason(), DateTimeUtil.formatDate(appointment.getAppointmentDate())
                    ));
                    if (data.record() != null) {
                        diagnosisField.setText(data.record().getDiagnosis());
                        symptomsArea.setText(data.record().getSymptoms() != null ? data.record().getSymptoms() : "");
                        prescriptionArea.setText(data.record().getPrescription());
                        if (data.record().getFollowUpDate() != null) {
                            followUpField.setText(data.record().getFollowUpDate().toString());
                        }
                    } else if (appointment.getReason() != null) {
                        symptomsArea.setText(appointment.getReason());
                    }
                } catch (Exception ex) {
                    patientBanner.setText("Patient: " + appointment.getPatientName());
                }
            }
        }.execute();
    }

    private void saveRecord() {
        LocalDate followUp = null;
        String followText = followUpField.getText().trim();
        if (!followText.isEmpty()) {
            try {
                followUp = LocalDate.parse(followText);
            } catch (DateTimeParseException ex) {
                UIHelper.showError(this, "Follow-up date must be YYYY-MM-DD.");
                return;
            }
        }
        LocalDate finalFollowUp = followUp;
        new SwingWorker<MedicalRecord, Void>() {
            @Override
            protected MedicalRecord doInBackground() throws Exception {
                return recordService.saveConsultationRecord(
                        appointment.getAppointmentId(),
                        diagnosisField.getText(),
                        symptomsArea.getText(),
                        prescriptionArea.getText(),
                        finalFollowUp
                );
            }

            @Override
            protected void done() {
                try {
                    get();
                    UIHelper.showSuccess(MedicalRecordDialog.this, "Consultation record saved and appointment marked Completed.");
                    dispose();
                    if (onSaved != null) {
                        onSaved.run();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UIHelper.showError(MedicalRecordDialog.this,
                            cause instanceof MedicareException ? cause.getMessage() : cause.getMessage());
                }
            }
        }.execute();
    }

    private record RecordPayload(Patient patient, MedicalRecord record) {
    }
}

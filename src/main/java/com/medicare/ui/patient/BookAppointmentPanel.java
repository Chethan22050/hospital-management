package com.medicare.ui.patient;

import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.Doctor;
import com.medicare.model.DoctorAvailability;
import com.medicare.model.Patient;
import com.medicare.security.SessionContext;
import com.medicare.service.AppointmentService;
import com.medicare.service.DoctorService;
import com.medicare.ui.components.CalendarPanel;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.shell.MainDashboardFrame;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import com.medicare.util.DateTimeUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * 3-Step Appointment Booking Workspace:
 * 1) Select Doctor (with specialization filter)
 * 2) Select Date on interactive CalendarPanel
 * 3) Select Available Time Slot & Confirm Appointment
 */
public class BookAppointmentPanel extends JPanel implements RefreshableView {

    private final MainDashboardFrame shell;
    private final DoctorService doctorService = new DoctorService();
    private final AppointmentService appointmentService = new AppointmentService();

    private final JComboBox<String> specializationCombo = new JComboBox<>();
    private final JTextField searchField = UIHelper.styledTextField("Search doctor name...");
    private final DefaultTableModel doctorTableModel;
    private final ModernTable doctorTable;
    private final CalendarPanel calendarPanel = new CalendarPanel();
    private final JPanel slotGridPanel = new JPanel(new GridLayout(0, 3, 8, 8));
    private final JLabel selectedDoctorLabel = new JLabel("Select a doctor from the left list");
    private final JLabel selectedSlotLabel = new JLabel("No slot selected");
    private final JTextField reasonField = UIHelper.styledTextField("e.g. Fever, Routine Checkup, Consultation");
    private final JTextField notesField = UIHelper.styledTextField("Optional symptoms or notes");
    private final JButton bookButton = UIHelper.tealButton("Confirm & Book Appointment");

    private List<Doctor> displayedDoctors = new ArrayList<>();
    private Doctor selectedDoctor;
    private LocalTime selectedSlot;
    private final List<JButton> slotButtons = new ArrayList<>();

    public BookAppointmentPanel(MainDashboardFrame shell) {
        this.shell = shell;
        setLayout(new GridLayout(1, 3, 16, 0));
        setBackground(ThemePalette.CANVAS_BG);

        // STEP 1: Select Doctor Card
        RoundedPanel doctorCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        doctorCard.setLayout(new BorderLayout(0, 10));
        doctorCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel step1Top = new JPanel();
        step1Top.setOpaque(false);
        step1Top.setLayout(new BoxLayout(step1Top, BoxLayout.Y_AXIS));
        JLabel s1Title = new JLabel("1. Select Doctor");
        s1Title.setFont(UIFonts.CARD_TITLE);
        s1Title.setForeground(ThemePalette.PRIMARY_BLUE);

        specializationCombo.setFont(UIFonts.BODY);
        specializationCombo.addActionListener(e -> loadDoctors());
        searchField.addActionListener(e -> loadDoctors());

        JPanel filterRow = new JPanel(new GridLayout(2, 1, 0, 6));
        filterRow.setOpaque(false);
        filterRow.add(specializationCombo);
        filterRow.add(searchField);

        step1Top.add(s1Title);
        step1Top.add(Box.createVerticalStrut(8));
        step1Top.add(filterRow);

        String[] docCols = {"Doctor", "Specialization", "Fee"};
        doctorTableModel = new DefaultTableModel(docCols, 0);
        doctorTable = new ModernTable(doctorTableModel);
        doctorTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onDoctorSelected();
            }
        });

        doctorCard.add(step1Top, BorderLayout.NORTH);
        doctorCard.add(ModernTable.wrapInScrollPane(doctorTable), BorderLayout.CENTER);

        // STEP 2: Calendar Date Card
        RoundedPanel calendarCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        calendarCard.setLayout(new BorderLayout(0, 10));
        calendarCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel calTop = new JPanel();
        calTop.setOpaque(false);
        calTop.setLayout(new BoxLayout(calTop, BoxLayout.Y_AXIS));
        JLabel s2Title = new JLabel("2. Select Appointment Date");
        s2Title.setFont(UIFonts.CARD_TITLE);
        s2Title.setForeground(ThemePalette.PRIMARY_BLUE);
        selectedDoctorLabel.setFont(UIFonts.SMALL);
        selectedDoctorLabel.setForeground(ThemePalette.TEXT_SECONDARY);
        calTop.add(s2Title);
        calTop.add(Box.createVerticalStrut(4));
        calTop.add(selectedDoctorLabel);

        calendarPanel.setOnDateSelected(date -> loadAvailableSlots());
        JLabel legend = new JLabel("Teal = Today | Light Blue = Working Day | Gray = Past");
        legend.setFont(UIFonts.SMALL);
        legend.setForeground(ThemePalette.TEXT_MUTED);

        calendarCard.add(calTop, BorderLayout.NORTH);
        calendarCard.add(calendarPanel, BorderLayout.CENTER);
        calendarCard.add(legend, BorderLayout.SOUTH);

        // STEP 3: Available Time Slots & Booking Form
        RoundedPanel bookingCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        bookingCard.setLayout(new BorderLayout(0, 12));
        bookingCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel slotTop = new JPanel();
        slotTop.setOpaque(false);
        slotTop.setLayout(new BoxLayout(slotTop, BoxLayout.Y_AXIS));
        JLabel s3Title = new JLabel("3. Choose Time & Confirm");
        s3Title.setFont(UIFonts.CARD_TITLE);
        s3Title.setForeground(ThemePalette.PRIMARY_BLUE);
        selectedSlotLabel.setFont(UIFonts.SMALL_BOLD);
        selectedSlotLabel.setForeground(ThemePalette.TEAL_TEXT);
        slotTop.add(s3Title);
        slotTop.add(Box.createVerticalStrut(4));
        slotTop.add(selectedSlotLabel);

        slotGridPanel.setOpaque(false);
        JScrollPane slotScroll = new JScrollPane(slotGridPanel);
        slotScroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_LIGHT));
        slotScroll.getViewport().setBackground(ThemePalette.SURFACE_WHITE);

        JPanel formBottom = new JPanel();
        formBottom.setOpaque(false);
        formBottom.setLayout(new BoxLayout(formBottom, BoxLayout.Y_AXIS));
        formBottom.add(UIHelper.fieldLabel("Reason for Visit *"));
        formBottom.add(Box.createVerticalStrut(4));
        formBottom.add(reasonField);
        formBottom.add(Box.createVerticalStrut(10));
        formBottom.add(UIHelper.fieldLabel("Additional Notes"));
        formBottom.add(Box.createVerticalStrut(4));
        formBottom.add(notesField);
        formBottom.add(Box.createVerticalStrut(14));

        bookButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        bookButton.addActionListener(e -> performBooking());
        formBottom.add(bookButton);

        bookingCard.add(slotTop, BorderLayout.NORTH);
        bookingCard.add(slotScroll, BorderLayout.CENTER);
        bookingCard.add(formBottom, BorderLayout.SOUTH);

        add(doctorCard);
        add(calendarCard);
        add(bookingCard);
    }

    @Override
    public void refreshData() {
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return doctorService.getSpecializations();
            }

            @Override
            protected void done() {
                try {
                    String current = (String) specializationCombo.getSelectedItem();
                    specializationCombo.removeAllItems();
                    specializationCombo.addItem("All");
                    for (String spec : get()) {
                        specializationCombo.addItem(spec);
                    }
                    if (current != null) {
                        specializationCombo.setSelectedItem(current);
                    }
                    loadDoctors();
                } catch (Exception ex) {
                    UIHelper.showError(BookAppointmentPanel.this, "Failed to load specializations: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void loadDoctors() {
        String selectedSpec = specializationCombo.getSelectedItem() != null
                ? specializationCombo.getSelectedItem().toString()
                : "All";
        String keyword = searchField.getText().trim().toLowerCase();

        new SwingWorker<List<Doctor>, Void>() {
            @Override
            protected List<Doctor> doInBackground() throws Exception {
                List<Doctor> docs = doctorService.getAvailableDoctors(selectedSpec);
                if (!keyword.isEmpty()) {
                    docs.removeIf(d -> !d.getFullName().toLowerCase().contains(keyword)
                            && !d.getSpecialization().toLowerCase().contains(keyword));
                }
                return docs;
            }

            @Override
            protected void done() {
                try {
                    displayedDoctors = get();
                    doctorTableModel.setRowCount(0);
                    for (Doctor d : displayedDoctors) {
                        doctorTableModel.addRow(new Object[]{
                                d.getFullName(),
                                d.getSpecialization(),
                                DateTimeUtil.formatCurrency(d.getConsultationFee())
                        });
                    }
                    if (!displayedDoctors.isEmpty()) {
                        doctorTable.setRowSelectionInterval(0, 0);
                    } else {
                        selectedDoctor = null;
                        selectedDoctorLabel.setText("No matching doctors found");
                        clearSlotButtons("No doctor selected");
                    }
                } catch (Exception ex) {
                    UIHelper.showError(BookAppointmentPanel.this, "Failed to load doctors: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void onDoctorSelected() {
        int viewRow = doctorTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = doctorTable.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedDoctors.size()) {
            return;
        }
        selectedDoctor = displayedDoctors.get(modelRow);
        selectedDoctorLabel.setText(String.format("<html>%s (%s) &middot; Room %s &middot; Fee %s</html>",
                selectedDoctor.getFullName(),
                selectedDoctor.getSpecialization(),
                selectedDoctor.getRoomNumber() != null ? selectedDoctor.getRoomNumber() : "-",
                DateTimeUtil.formatCurrency(selectedDoctor.getConsultationFee())));

        new SwingWorker<List<DoctorAvailability>, Void>() {
            @Override
            protected List<DoctorAvailability> doInBackground() throws Exception {
                return doctorService.getDoctorAvailability(selectedDoctor.getDoctorId());
            }

            @Override
            protected void done() {
                try {
                    Set<DayOfWeek> workingDays = new HashSet<>();
                    for (DoctorAvailability da : get()) {
                        if (da.isActive()) {
                            workingDays.add(da.getDayOfWeek());
                        }
                    }
                    calendarPanel.setHighlightedWorkingDays(workingDays);
                    if (!workingDays.isEmpty() && !workingDays.contains(calendarPanel.getSelectedDate().getDayOfWeek())) {
                        LocalDate nextOpen = LocalDate.now().plusDays(1);
                        for (int i = 0; i < 7; i++) {
                            if (workingDays.contains(nextOpen.getDayOfWeek())) {
                                calendarPanel.setSelectedDate(nextOpen);
                                break;
                            }
                            nextOpen = nextOpen.plusDays(1);
                        }
                    }
                    loadAvailableSlots();
                } catch (Exception ignored) {
                    loadAvailableSlots();
                }
            }
        }.execute();
    }

    private void loadAvailableSlots() {
        selectedSlot = null;
        selectedSlotLabel.setText("Loading slots for " + DateTimeUtil.formatDate(calendarPanel.getSelectedDate()) + "...");
        if (selectedDoctor == null) {
            clearSlotButtons("Select a doctor first");
            return;
        }
        LocalDate date = calendarPanel.getSelectedDate();

        new SwingWorker<List<LocalTime>, Void>() {
            @Override
            protected List<LocalTime> doInBackground() throws Exception {
                return appointmentService.getAvailableTimeSlots(selectedDoctor.getDoctorId(), date);
            }

            @Override
            protected void done() {
                try {
                    List<LocalTime> slots = get();
                    slotGridPanel.removeAll();
                    slotButtons.clear();

                    if (slots.isEmpty()) {
                        selectedSlotLabel.setText("No available slots on " + DateTimeUtil.formatDate(date));
                        clearSlotButtons("Doctor unavailable or fully booked on this date.");
                        return;
                    }

                    selectedSlotLabel.setText(slots.size() + " slots available on " + DateTimeUtil.formatDate(date));
                    for (LocalTime slot : slots) {
                        JButton btn = new JButton(DateTimeUtil.formatTime(slot));
                        btn.setFont(UIFonts.SMALL_BOLD);
                        btn.setFocusPainted(false);
                        btn.setPreferredSize(new Dimension(96, 36));
                        btn.setBackground(ThemePalette.SURFACE_TINT);
                        btn.setForeground(ThemePalette.PRIMARY_BLUE);
                        btn.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_LIGHT));
                        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        btn.addActionListener(e -> selectSlotButton(btn, slot));
                        slotButtons.add(btn);
                        slotGridPanel.add(btn);
                    }
                    slotGridPanel.revalidate();
                    slotGridPanel.repaint();
                } catch (Exception ex) {
                    clearSlotButtons("Unable to load slots: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void selectSlotButton(JButton activeBtn, LocalTime slot) {
        selectedSlot = slot;
        for (JButton b : slotButtons) {
            boolean isCurrent = b == activeBtn;
            b.setBackground(isCurrent ? ThemePalette.TEAL_ACCENT : ThemePalette.SURFACE_TINT);
            b.setForeground(isCurrent ? Color.WHITE : ThemePalette.PRIMARY_BLUE);
        }
        selectedSlotLabel.setText("Selected: " + DateTimeUtil.formatDate(calendarPanel.getSelectedDate())
                + " at " + DateTimeUtil.formatTime(slot));
    }

    private void clearSlotButtons(String message) {
        slotGridPanel.removeAll();
        slotButtons.clear();
        JLabel empty = new JLabel(message);
        empty.setFont(UIFonts.SMALL);
        empty.setForeground(ThemePalette.TEXT_MUTED);
        slotGridPanel.add(empty);
        slotGridPanel.revalidate();
        slotGridPanel.repaint();
    }

    private void performBooking() {
        if (!(SessionContext.getCurrentUser() instanceof Patient patient)) {
            UIHelper.showError(this, "Only patient accounts can book from this panel.");
            return;
        }
        if (selectedDoctor == null) {
            UIHelper.showError(this, "Please select a doctor first.");
            return;
        }
        if (selectedSlot == null) {
            UIHelper.showError(this, "Please choose an available time slot.");
            return;
        }

        LocalDate date = calendarPanel.getSelectedDate();
        String reason = reasonField.getText();
        String notes = notesField.getText();

        bookButton.setEnabled(false);
        bookButton.setText("Booking...");

        new SwingWorker<Appointment, Void>() {
            @Override
            protected Appointment doInBackground() throws Exception {
                return appointmentService.bookAppointment(
                        patient.getPatientId(),
                        selectedDoctor.getDoctorId(),
                        date,
                        selectedSlot,
                        reason,
                        notes
                );
            }

            @Override
            protected void done() {
                bookButton.setEnabled(true);
                bookButton.setText("Confirm & Book Appointment");
                try {
                    Appointment appt = get();
                    reasonField.setText("");
                    notesField.setText("");
                    showConfirmationDialog(appt);
                    loadAvailableSlots();
                    shell.navigateTo("MY_APPOINTMENTS");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof MedicareException)
                            ? cause.getMessage()
                            : "Booking failed: " + cause.getMessage();
                    UIHelper.showError(BookAppointmentPanel.this, msg);
                }
            }
        }.execute();
    }

    private void showConfirmationDialog(Appointment appt) {
        String html = String.format("""
                <html><div style='font-family:Segoe UI;width:320px;'>
                  <h3 style='color:#0D9488;margin:0 0 8px 0;'>Appointment Confirmed</h3>
                  <p><b>Booking Code:</b> %s<br>
                  <b>Doctor:</b> %s (%s)<br>
                  <b>Date & Time:</b> %s at %s<br>
                  <b>Room:</b> %s<br>
                  <b>Consultation Fee:</b> %s</p>
                </div></html>
                """,
                appt.getBookingCode(),
                appt.getDoctorName(),
                appt.getDoctorSpecialization(),
                DateTimeUtil.formatDate(appt.getAppointmentDate()),
                DateTimeUtil.formatTime(appt.getAppointmentTime()),
                appt.getRoomNumber() != null ? appt.getRoomNumber() : "-",
                DateTimeUtil.formatCurrency(appt.getConsultationFee()));
        JOptionPane.showMessageDialog(this, html, "Booking Confirmation", JOptionPane.INFORMATION_MESSAGE);
    }
}

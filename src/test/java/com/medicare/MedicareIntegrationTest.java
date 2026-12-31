package com.medicare;

import static org.junit.jupiter.api.Assertions.*;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.SchedulingConflictException;
import com.medicare.model.Appointment;
import com.medicare.model.Bill;
import com.medicare.model.Doctor;
import com.medicare.model.Patient;
import com.medicare.model.Payment;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.model.enums.BillStatus;
import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import com.medicare.model.enums.PaymentMethod;
import com.medicare.security.SessionContext;
import com.medicare.service.AppointmentService;
import com.medicare.service.AuthService;
import com.medicare.service.BillingService;
import com.medicare.service.DashboardService;
import com.medicare.service.DoctorService;
import com.medicare.service.MedicalRecordService;
import com.medicare.util.InvoiceExporter;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * End-to-end JDBC integration test verifying Auth, Appointment Slot Logic,
 * Double-Booking Prevention, Medical Records, Billing, Payments, and File Export.
 */
class MedicareIntegrationTest {

    private final AuthService authService = new AuthService();
    private final DoctorService doctorService = new DoctorService();
    private final AppointmentService appointmentService = new AppointmentService();
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final BillingService billingService = new BillingService();
    private final DashboardService dashboardService = new DashboardService();

    @AfterEach
    void tearDown() {
        SessionContext.logout();
    }

    @Test
    void fullWorkflowShouldPersistAndEnforceConstraintsInMySql() throws Exception {
        Assumptions.assumeTrue(DatabaseConnection.testConnection(), "MySQL server must be running on localhost:3306");

        // 1. Login as seeded Admin
        authService.login("admin", "Admin@123");
        assertNotNull(SessionContext.getCurrentUser());

        // 2. Register a fresh test patient
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);
        Patient newPatient = authService.registerPatient(
                "testpat" + suffix,
                "testpat" + suffix + "@medicare.in",
                "Patient@123",
                "Test Integration Patient",
                LocalDate.of(2002, 4, 15),
                Gender.MALE,
                BloodGroup.O_POS,
                "9845098450",
                "Chikkamagaluru, Karnataka",
                "9845011111"
        );
        assertTrue(newPatient.getPatientId() > 0);

        // 3. Find a seeded available doctor and pick the next Monday
        List<Doctor> doctors = doctorService.getAvailableDoctors("All");
        assertFalse(doctors.isEmpty());
        Doctor doctor = doctors.get(0);

        LocalDate nextMonday = LocalDate.now().plusDays(1);
        while (nextMonday.getDayOfWeek() != DayOfWeek.MONDAY) {
            nextMonday = nextMonday.plusDays(1);
        }

        // Login as the newly registered patient
        SessionContext.logout();
        authService.login(newPatient.getUsername(), "Patient@123");

        List<LocalTime> slots = appointmentService.getAvailableTimeSlots(doctor.getDoctorId(), nextMonday);
        assertFalse(slots.isEmpty());
        LocalTime chosenSlot = slots.get(0);

        // 4. Book appointment
        Appointment appt = appointmentService.bookAppointment(
                newPatient.getPatientId(),
                doctor.getDoctorId(),
                nextMonday,
                chosenSlot,
                "Integration Checkup"
        );
        assertEquals(AppointmentStatus.CONFIRMED, appt.getStatus());

        // 5. Verify double-booking is blocked
        LocalDate conflictDate = nextMonday;
        assertThrows(SchedulingConflictException.class, () ->
                appointmentService.bookAppointment(
                        newPatient.getPatientId(),
                        doctor.getDoctorId(),
                        conflictDate,
                        chosenSlot,
                        "Duplicate Booking Attempt"
                )
        );

        // 6. Login as the assigned Doctor and save Medical Record
        SessionContext.logout();
        authService.login(doctor.getUsername(), "Doctor@123");
        var record = recordService.saveConsultationRecord(
                appt.getAppointmentId(),
                "Mild Viral Fever",
                "Fever & Fatigue",
                "Paracetamol 500mg SOS, Hydration",
                nextMonday.plusDays(7)
        );
        assertTrue(record.getRecordId() > 0);
        assertEquals(AppointmentStatus.COMPLETED,
                appointmentService.getAppointmentById(appt.getAppointmentId()).getStatus());

        // 7. Login as Admin, generate bill, record full payment, and export invoice file
        SessionContext.logout();
        authService.login("admin", "Admin@123");
        Bill bill = billingService.generateBill(
                appt.getAppointmentId(),
                new BigDecimal("200.00"),
                BigDecimal.ZERO,
                "Lab Screening"
        );
        assertEquals(BillStatus.UNPAID, bill.getBillStatus());

        Payment payment = billingService.recordPayment(
                bill.getBillId(),
                bill.getTotalAmount(),
                PaymentMethod.UPI,
                "Test UPI Settlement"
        );
        assertNotNull(payment.getTransactionRef());
        Bill updatedBill = billingService.getBillById(bill.getBillId());
        assertEquals(BillStatus.PAID, updatedBill.getBillStatus());

        List<Payment> billPayments = billingService.getPaymentsForBill(bill.getBillId());
        InvoiceExporter exporter = new InvoiceExporter(updatedBill, billPayments);
        File exported = exporter.exportToFile(new File("target/test-invoice-" + updatedBill.getInvoiceNumber() + ".txt"));
        assertTrue(exported.exists());
        assertTrue(Files.readString(exported.toPath()).contains(updatedBill.getInvoiceNumber()));

        var summary = dashboardService.loadSystemSummary();
        assertTrue(summary.totalPatients() >= 1);
        assertTrue(summary.totalDoctors() >= 1);
    }
}

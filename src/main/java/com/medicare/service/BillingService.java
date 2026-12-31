package com.medicare.service;

import com.medicare.config.AppConfig;
import com.medicare.dao.AppointmentDAO;
import com.medicare.dao.BillDAO;
import com.medicare.dao.PaymentDAO;
import com.medicare.exception.MedicareException;
import com.medicare.exception.ValidationException;
import com.medicare.model.Appointment;
import com.medicare.model.Bill;
import com.medicare.model.Payment;
import com.medicare.model.User;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.model.enums.BillStatus;
import com.medicare.model.enums.PaymentMethod;
import com.medicare.model.enums.Role;
import com.medicare.security.AuthorizationGuard;
import com.medicare.security.SessionContext;
import com.medicare.util.AuditLogger;
import com.medicare.util.InputValidator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service layer for generating appointment bills, calculating taxes, and settling payments.
 */
public class BillingService {

    private final BillDAO billDAO = new BillDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();

    public Bill generateBill(int appointmentId, BigDecimal extraCharges,
                             BigDecimal discountAmount, String notes) throws MedicareException {
        AuthorizationGuard.requireRoles(Role.ADMIN, Role.DOCTOR);

        Appointment appt = appointmentDAO.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found."));
        if (appt.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ValidationException("Cannot generate a bill for a cancelled appointment.");
        }
        Optional<Bill> existing = billDAO.findByAppointmentId(appointmentId);
        if (existing.isPresent()) {
            throw new ValidationException("An invoice (" + existing.get().getInvoiceNumber() + ") already exists for this appointment.");
        }

        BigDecimal consultFee = InputValidator.validateNonNegativeMoney(appt.getConsultationFee(), "Consultation Fee");
        BigDecimal validExtra = InputValidator.validateNonNegativeMoney(
                extraCharges != null ? extraCharges : BigDecimal.ZERO, "Extra Charges");
        BigDecimal validDiscount = InputValidator.validateNonNegativeMoney(
                discountAmount != null ? discountAmount : BigDecimal.ZERO, "Discount");

        if (validDiscount.compareTo(consultFee.add(validExtra)) > 0) {
            throw new ValidationException("Discount cannot exceed gross bill charges.");
        }

        String invoiceNo = billDAO.generateNextInvoiceNumber();
        Bill bill = new Bill(
                invoiceNo,
                appointmentId,
                appt.getPatientId(),
                consultFee,
                validExtra,
                validDiscount,
                AppConfig.getTaxRate(),
                notes != null ? notes.trim() : ""
        );
        Bill saved = billDAO.save(bill);
        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "BILL_GENERATED", saved.getInvoiceNumber() + " Total=" + saved.getTotalAmount());
        return saved;
    }

    public Payment recordPayment(int billId, BigDecimal amountPaid, PaymentMethod method, String remarks)
            throws MedicareException {
        Bill bill = billDAO.findById(billId)
                .orElseThrow(() -> new ValidationException("Bill not found."));
        AuthorizationGuard.requirePatientSelfOrAdmin(bill.getPatientId());

        BigDecimal validAmount = InputValidator.validatePositiveMoney(amountPaid, "Payment Amount");
        if (method == null) {
            throw new ValidationException("Payment method is required.");
        }
        BigDecimal balanceDue = bill.getBalanceDue();
        if (balanceDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("This invoice is already fully paid.");
        }
        if (validAmount.compareTo(balanceDue) > 0) {
            throw new ValidationException("Payment exceeds remaining balance due (" + balanceDue + ").");
        }

        BigDecimal newTotalPaid = bill.getPaidAmount().add(validAmount);
        BillStatus nextStatus = newTotalPaid.compareTo(bill.getTotalAmount()) >= 0
                ? BillStatus.PAID
                : BillStatus.PARTIAL;

        String txRef = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Payment payment = new Payment(billId, validAmount, method, txRef,
                remarks != null ? remarks.trim() : "Payment received");
        Payment saved = paymentDAO.saveWithBillStatusUpdate(payment, nextStatus);

        AuditLogger.log(SessionContext.getCurrentUser().getUsername(),
                "PAYMENT_RECORDED", txRef + " Bill=" + bill.getInvoiceNumber() + " Amount=" + validAmount);
        return saved;
    }

    public List<Bill> getBillsForCurrentUser() throws MedicareException {
        User current = AuthorizationGuard.requireAuthenticated();
        if (current.getRole() == Role.ADMIN || current.getRole() == Role.DOCTOR) {
            return billDAO.findAll();
        }
        return billDAO.findByPatientId(SessionContext.getCurrentPatientId());
    }

    public List<Payment> getPaymentHistoryForCurrentUser() throws MedicareException {
        User current = AuthorizationGuard.requireAuthenticated();
        if (current.getRole() == Role.ADMIN || current.getRole() == Role.DOCTOR) {
            return paymentDAO.findAll();
        }
        return paymentDAO.findByPatientId(SessionContext.getCurrentPatientId());
    }

    public List<Payment> getPaymentsForBill(int billId) throws MedicareException {
        Bill bill = billDAO.findById(billId)
                .orElseThrow(() -> new ValidationException("Bill not found."));
        AuthorizationGuard.requirePatientAccess(bill.getPatientId());
        return paymentDAO.findByBillId(billId);
    }

    public Bill getBillById(int billId) throws MedicareException {
        Bill bill = billDAO.findById(billId)
                .orElseThrow(() -> new ValidationException("Bill not found."));
        AuthorizationGuard.requirePatientAccess(bill.getPatientId());
        return bill;
    }

    public List<Appointment> getUnbilledAppointments() throws MedicareException {
        AuthorizationGuard.requireRoles(Role.ADMIN, Role.DOCTOR);
        List<Appointment> all = appointmentDAO.findAll();
        List<Bill> bills = billDAO.findAll();
        java.util.Set<Integer> billedApptIds = new java.util.HashSet<>();
        for (Bill b : bills) {
            billedApptIds.add(b.getAppointmentId());
        }
        List<Appointment> unbilled = new java.util.ArrayList<>();
        for (Appointment a : all) {
            if (a.getStatus() != AppointmentStatus.CANCELLED && !billedApptIds.contains(a.getAppointmentId())) {
                unbilled.add(a);
            }
        }
        return unbilled;
    }
}

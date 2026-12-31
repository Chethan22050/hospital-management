package com.medicare.model;

import com.medicare.model.enums.BillStatus;
import com.medicare.model.interfaces.Billable;
import com.medicare.model.interfaces.Identifiable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Invoice / Bill entity implementing Billable and Identifiable.
 */
public class Bill implements Identifiable, Billable {

    private int billId;
    private String invoiceNumber;
    private int appointmentId;
    private int patientId;
    private BigDecimal consultationFee = BigDecimal.ZERO;
    private BigDecimal extraCharges = BigDecimal.ZERO;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private BigDecimal taxAmount = BigDecimal.ZERO;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private BillStatus billStatus = BillStatus.UNPAID;
    private String notes;
    private LocalDateTime generatedAt;

    // Joined display fields
    private String bookingCode;
    private String patientName;
    private String patientPhone;
    private String doctorName;
    private LocalDate appointmentDate;
    private BigDecimal paidAmount = BigDecimal.ZERO;

    public Bill() {
    }

    public Bill(String invoiceNumber, int appointmentId, int patientId,
                BigDecimal consultationFee, BigDecimal extraCharges,
                BigDecimal discountAmount, BigDecimal taxRate, String notes) {
        this.invoiceNumber = invoiceNumber;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.consultationFee = nonNegative(consultationFee);
        this.extraCharges = nonNegative(extraCharges);
        this.discountAmount = nonNegative(discountAmount);
        this.notes = notes;
        recalculateTotals(taxRate);
    }

    private static BigDecimal nonNegative(BigDecimal val) {
        if (val == null || val.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return val.setScale(2, RoundingMode.HALF_UP);
    }

    public final void recalculateTotals(BigDecimal taxRate) {
        this.taxAmount = calculateTax(taxRate);
        this.totalAmount = calculateNetTotal(taxRate);
    }

    @Override
    public BigDecimal calculateSubtotal() {
        BigDecimal gross = nonNegative(consultationFee).add(nonNegative(extraCharges));
        BigDecimal net = gross.subtract(nonNegative(discountAmount));
        return net.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : net.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculateTax(BigDecimal taxRate) {
        BigDecimal rate = nonNegative(taxRate);
        return calculateSubtotal().multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculateNetTotal(BigDecimal taxRate) {
        return calculateSubtotal().add(calculateTax(taxRate)).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getBalanceDue() {
        BigDecimal due = nonNegative(totalAmount).subtract(nonNegative(paidAmount));
        return due.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : due.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public int getId() {
        return billId;
    }

    @Override
    public void setId(int id) {
        this.billId = id;
    }

    public int getBillId() {
        return billId;
    }

    public void setBillId(int billId) {
        this.billId = billId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(int appointmentId) {
        this.appointmentId = appointmentId;
    }

    public int getPatientId() {
        return patientId;
    }

    public void setPatientId(int patientId) {
        this.patientId = patientId;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = nonNegative(consultationFee);
    }

    public BigDecimal getExtraCharges() {
        return extraCharges;
    }

    public void setExtraCharges(BigDecimal extraCharges) {
        this.extraCharges = nonNegative(extraCharges);
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = nonNegative(discountAmount);
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(BigDecimal taxAmount) {
        this.taxAmount = nonNegative(taxAmount);
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = nonNegative(totalAmount);
    }

    public BillStatus getBillStatus() {
        return billStatus;
    }

    public void setBillStatus(BillStatus billStatus) {
        this.billStatus = billStatus;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getBookingCode() {
        return bookingCode;
    }

    public void setBookingCode(String bookingCode) {
        this.bookingCode = bookingCode;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getPatientPhone() {
        return patientPhone;
    }

    public void setPatientPhone(String patientPhone) {
        this.patientPhone = patientPhone;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = nonNegative(paidAmount);
    }
}

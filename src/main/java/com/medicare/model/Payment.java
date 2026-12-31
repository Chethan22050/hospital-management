package com.medicare.model;

import com.medicare.model.enums.PaymentMethod;
import com.medicare.model.interfaces.Identifiable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Payment transaction recorded against a generated Bill.
 */
public class Payment implements Identifiable {

    private int paymentId;
    private int billId;
    private BigDecimal amountPaid;
    private PaymentMethod paymentMethod;
    private String transactionRef;
    private LocalDateTime paymentDate;
    private String remarks;

    // Joined display fields
    private String invoiceNumber;
    private String patientName;

    public Payment() {
    }

    public Payment(int billId, BigDecimal amountPaid, PaymentMethod paymentMethod,
                   String transactionRef, String remarks) {
        this.billId = billId;
        this.amountPaid = amountPaid;
        this.paymentMethod = paymentMethod;
        this.transactionRef = transactionRef;
        this.remarks = remarks;
        this.paymentDate = LocalDateTime.now();
    }

    @Override
    public int getId() {
        return paymentId;
    }

    @Override
    public void setId(int id) {
        this.paymentId = id;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public int getBillId() {
        return billId;
    }

    public void setBillId(int billId) {
        this.billId = billId;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(BigDecimal amountPaid) {
        this.amountPaid = amountPaid;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public void setTransactionRef(String transactionRef) {
        this.transactionRef = transactionRef;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }
}

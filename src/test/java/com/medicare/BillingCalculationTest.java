package com.medicare;

import static org.junit.jupiter.api.Assertions.*;

import com.medicare.model.Bill;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BillingCalculationTest {

    @Test
    void billShouldComputeSubtotalTaxAndNetTotalAccurately() {
        Bill bill = new Bill(
                "INV-2026-0001",
                1,
                1,
                new BigDecimal("600.00"),
                new BigDecimal("400.00"),
                new BigDecimal("100.00"),
                new BigDecimal("0.05"),
                "Consultation + CBC Lab"
        );
        // Gross = 1000, Discount = 100 -> Subtotal = 900.00, 5% Tax = 45.00 -> Total = 945.00
        assertEquals(new BigDecimal("900.00"), bill.calculateSubtotal());
        assertEquals(new BigDecimal("45.00"), bill.getTaxAmount());
        assertEquals(new BigDecimal("945.00"), bill.getTotalAmount());
        assertEquals(new BigDecimal("945.00"), bill.getBalanceDue());

        bill.setPaidAmount(new BigDecimal("500.00"));
        assertEquals(new BigDecimal("445.00"), bill.getBalanceDue());
    }
}

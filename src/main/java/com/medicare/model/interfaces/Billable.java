package com.medicare.model.interfaces;

import java.math.BigDecimal;

/**
 * Contract for financial entities capable of computing payable totals.
 */
public interface Billable {
    BigDecimal calculateSubtotal();
    BigDecimal calculateTax(BigDecimal taxRate);
    BigDecimal calculateNetTotal(BigDecimal taxRate);
}

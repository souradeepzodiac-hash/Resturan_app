package com.restaurant.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Tax, discount and total calculations used by POS, receipts and reports.
 */
public final class OrderCalculator {
    private OrderCalculator() {
    }

    public static BigDecimal lineTotal(BigDecimal unitPrice, int quantity) {
        Validators.requirePositive(unitPrice, "Price");
        Validators.requireQuantity(quantity, "Quantity");
        return Money.multiply(unitPrice, BigDecimal.valueOf(quantity));
    }

    public static BigDecimal taxAmount(BigDecimal subtotal, BigDecimal taxRatePercent) {
        Validators.requirePositive(subtotal, "Subtotal");
        Validators.requirePositive(taxRatePercent, "Tax rate");
        return Money.percent(subtotal, taxRatePercent);
    }

    /**
     * Discount may be a fixed amount or a percent of subtotal.
     */
    public static BigDecimal discountAmount(BigDecimal subtotal, BigDecimal discountValue, boolean percent) {
        Validators.requirePositive(subtotal, "Subtotal");
        Validators.requirePositive(discountValue, "Discount");
        BigDecimal amount = percent ? Money.percent(subtotal, discountValue) : Money.of(discountValue);
        if (amount.compareTo(subtotal) > 0) {
            throw new ValidationException("Discount cannot exceed the subtotal.");
        }
        return amount;
    }

    public static BigDecimal grandTotal(BigDecimal subtotal, BigDecimal tax, BigDecimal discount) {
        BigDecimal total = Money.of(subtotal).add(Money.of(tax)).subtract(Money.of(discount));
        if (total.compareTo(BigDecimal.ZERO) < 0) {
            return Money.ZERO;
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal changeDue(BigDecimal tendered, BigDecimal total) {
        Validators.requirePositive(tendered, "Amount tendered");
        Validators.requirePositive(total, "Total");
        if (tendered.compareTo(total) < 0) {
            throw new ValidationException("Amount tendered is less than the order total.");
        }
        return Money.subtract(tendered, total);
    }
}

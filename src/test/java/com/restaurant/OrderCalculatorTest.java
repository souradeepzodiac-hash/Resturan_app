package com.restaurant;

import com.restaurant.utils.OrderCalculator;
import com.restaurant.utils.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderCalculatorTest {
    @Test
    void lineTotalMultipliesPriceAndQuantity() {
        assertEquals(new BigDecimal("30.00"),
                OrderCalculator.lineTotal(new BigDecimal("15.00"), 2));
    }

    @Test
    void taxIsTenPercentByDefaultExample() {
        assertEquals(new BigDecimal("4.30"),
                OrderCalculator.taxAmount(new BigDecimal("43.00"), new BigDecimal("10")));
    }

    @Test
    void percentDiscountIsCappedBySubtotal() {
        assertEquals(new BigDecimal("4.30"),
                OrderCalculator.discountAmount(new BigDecimal("43.00"), new BigDecimal("10"), true));
        assertThrows(ValidationException.class,
                () -> OrderCalculator.discountAmount(new BigDecimal("10.00"), new BigDecimal("20.00"), false));
    }

    @Test
    void grandTotalAppliesTaxAndDiscount() {
        assertEquals(new BigDecimal("45.30"),
                OrderCalculator.grandTotal(new BigDecimal("43.00"), new BigDecimal("4.30"), new BigDecimal("2.00")));
    }

    @Test
    void cashChangeRequiresFullTender() {
        assertEquals(new BigDecimal("4.70"),
                OrderCalculator.changeDue(new BigDecimal("50.00"), new BigDecimal("45.30")));
        assertThrows(ValidationException.class,
                () -> OrderCalculator.changeDue(new BigDecimal("10.00"), new BigDecimal("45.30")));
    }

    @Test
    void rejectsNegativeInputs() {
        assertThrows(ValidationException.class, () -> OrderCalculator.lineTotal(new BigDecimal("-1"), 1));
        assertThrows(ValidationException.class, () -> OrderCalculator.lineTotal(new BigDecimal("1.00"), -1));
    }
}

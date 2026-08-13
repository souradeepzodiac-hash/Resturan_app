package com.restaurant.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Currency helpers. All money is rounded to two decimal places.
 */
public final class Money {
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private Money() {
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(BigDecimal value) {
        if (value == null) {
            return ZERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(String value) {
        if (value == null || value.isBlank()) {
            return ZERO;
        }
        return new BigDecimal(value.trim()).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return of(a).add(of(b));
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return of(a).subtract(of(b));
    }

    public static BigDecimal multiply(BigDecimal a, BigDecimal b) {
        return of(a).multiply(of(b)).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal percent(BigDecimal amount, BigDecimal ratePercent) {
        return of(amount).multiply(of(ratePercent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public static String format(BigDecimal amount, String symbol) {
        String prefix = (symbol == null || symbol.isBlank()) ? "$" : symbol;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return prefix + nf.format(of(amount));
    }

    public static String format(double amount, String symbol) {
        return format(of(amount), symbol);
    }
}

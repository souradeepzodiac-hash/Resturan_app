package com.restaurant.reports;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.OrderItem;
import com.restaurant.models.Payment;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.utils.Money;

import java.time.format.DateTimeFormatter;

public final class ReceiptFormatter {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private ReceiptFormatter() {
    }

    public static String format(RestaurantOrder order) {
        String symbol = SettingsCache.currency();
        StringBuilder sb = new StringBuilder();
        line(sb, "=".repeat(40));
        center(sb, SettingsCache.restaurantName());
        center(sb, SettingsCache.address());
        center(sb, SettingsCache.phone());
        line(sb, "=".repeat(40));
        sb.append("Order #: ").append(order.getOrderNumber()).append('\n');
        if (order.getOrderDate() != null) {
            sb.append("Date: ").append(order.getOrderDate().format(DATE)).append('\n');
            sb.append("Time: ").append(order.getOrderDate().format(TIME)).append('\n');
        }
        sb.append("Type: ").append(nullToDash(order.getOrderType())).append('\n');
        sb.append("Table: ").append(order.getTableNumber() == null ? "Takeaway" : order.getTableNumber()).append('\n');
        sb.append("Cashier: ").append(nullToDash(order.getEmployeeName())).append('\n');
        if (order.getCustomerName() != null && !order.getCustomerName().isBlank()) {
            sb.append("Customer: ").append(order.getCustomerName()).append('\n');
        }
        line(sb, "-".repeat(40));
        sb.append(String.format("%-18s %4s %10s%n", "Item", "Qty", "Price"));
        line(sb, "-".repeat(40));
        for (OrderItem item : order.getItems()) {
            sb.append(String.format("%-18s %4d %10s%n",
                    trim(item.getItemName(), 18),
                    item.getQuantity(),
                    Money.format(item.getLineTotal(), symbol)));
            if (item.getSpecialInstructions() != null && !item.getSpecialInstructions().isBlank()) {
                sb.append("  * ").append(item.getSpecialInstructions()).append('\n');
            }
        }
        line(sb, "-".repeat(40));
        sb.append(String.format("%-24s %10s%n", "Subtotal", Money.format(order.getSubtotal(), symbol)));
        sb.append(String.format("%-24s %10s%n", "GST", Money.format(order.getTaxAmount(), symbol)));
        sb.append(String.format("%-24s %10s%n", "Discount", Money.format(order.getDiscountAmount(), symbol)));
        line(sb, "-".repeat(40));
        sb.append(String.format("%-24s %10s%n", "TOTAL", Money.format(order.getTotalAmount(), symbol)));
        line(sb, "-".repeat(40));
        String method = "Unpaid";
        if (order.getPayments() != null && !order.getPayments().isEmpty()) {
            Payment last = order.getPayments().get(order.getPayments().size() - 1);
            method = last.getMethod();
        } else if (order.getPaymentStatus() != null) {
            method = order.getPaymentStatus();
        }
        sb.append("Payment: ").append(method).append('\n');
        center(sb, SettingsCache.receiptFooter());
        line(sb, "=".repeat(40));
        return sb.toString();
    }

    private static void center(StringBuilder sb, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        int pad = Math.max(0, (40 - text.length()) / 2);
        sb.append(" ".repeat(pad)).append(text).append('\n');
    }

    private static void line(StringBuilder sb, String value) {
        sb.append(value).append('\n');
    }

    private static String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }

    private static String nullToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}

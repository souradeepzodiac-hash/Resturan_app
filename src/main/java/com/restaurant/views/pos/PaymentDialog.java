package com.restaurant.views.pos;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.Payment;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.services.OrderService;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UiComponents;
import com.restaurant.reports.ReceiptPrinter;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.math.BigDecimal;

public class PaymentDialog extends JDialog {
    private RestaurantOrder completed;

    public PaymentDialog(Frame owner, RestaurantOrder order, OrderService orderService) {
        this(owner, order, orderService, Payment.CASH);
    }

    public PaymentDialog(Frame owner, RestaurantOrder order, OrderService orderService, String preferredMethod) {
        super(owner, "Take payment", true);
        setSize(420, 300);
        setLocationRelativeTo(owner);
        JComboBox<String> method = new JComboBox<>(new String[]{Payment.CASH, Payment.CARD, Payment.OTHER});
        if (preferredMethod != null) {
            method.setSelectedItem(preferredMethod);
        }
        JTextField tendered = UiComponents.field(Money.format(order.getTotalAmount(), SettingsCache.currency()));
        tendered.setText(order.getTotalAmount().toPlainString());
        JTextField reference = UiComponents.field("Optional reference");
        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        form.add(UiComponents.labeled("Amount due", new javax.swing.JLabel(
                Money.format(order.getTotalAmount(), SettingsCache.currency()))));
        form.add(UiComponents.labeled("Payment method", method));
        form.add(UiComponents.labeled("Amount tendered", tendered));
        form.add(UiComponents.labeled("Reference", reference));
        JButton pay = UiComponents.primaryButton("Complete order");
        pay.addActionListener(e -> {
            try {
                BigDecimal amount = Money.of(tendered.getText());
                completed = orderService.completeWithPayment(order.getOrderId(),
                        String.valueOf(method.getSelectedItem()), amount, reference.getText());
                if (Dialogs.confirm(this, "Payment recorded. Print receipt now?")) {
                    try {
                        ReceiptPrinter.print(completed);
                    } catch (Exception printEx) {
                        Dialogs.handle(this, printEx);
                    }
                } else {
                    ReceiptPrinter.save(completed);
                }
                dispose();
            } catch (Exception ex) {
                Dialogs.handle(this, ex);
            }
        });
        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 16, 16, 16));
        south.add(pay, BorderLayout.EAST);
        add(form, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    public RestaurantOrder getCompleted() {
        return completed;
    }
}

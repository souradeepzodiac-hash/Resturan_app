package com.restaurant.views.kitchen;

import com.restaurant.models.OrderItem;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.services.OrderService;
import com.restaurant.utils.AppEvents;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class KitchenPanel extends JPanel implements MainFrame.Refreshable {
    private final OrderService orderService = new OrderService();
    private final JPanel board = new JPanel(new GridLayout(0, 3, 12, 12));

    public KitchenPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(UiComponents.heading("Kitchen display"), BorderLayout.NORTH);
        board.setOpaque(false);
        JScrollPane scroll = new JScrollPane(board);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
        AppEvents.subscribe(AppEvents.ORDER_CHANGED, p -> refresh());
        new Timer(15_000, e -> refresh()).start();
        refresh();
    }

    @Override
    public void refresh() {
        board.removeAll();
        List<RestaurantOrder> queue = orderService.kitchenQueue();
        for (RestaurantOrder order : queue) {
            board.add(ticket(order));
        }
        if (queue.isEmpty()) {
            board.add(UiComponents.muted("No tickets in the kitchen queue."));
        }
        board.revalidate();
        board.repaint();
    }

    private JPanel ticket(RestaurantOrder order) {
        JPanel card = UiComponents.card();
        Color color = UITheme.statusColor(order.getOrderStatus());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 4),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        String when = order.getOrderDate() == null ? "" : order.getOrderDate().format(DateTimeFormatter.ofPattern("HH:mm"));
        JLabel head = new JLabel("<html><b>" + order.getOrderNumber() + "</b><br>Table "
                + (order.getTableNumber() == null ? "-" : order.getTableNumber())
                + " · " + when + "<br>" + order.getOrderStatus() + "</html>");
        head.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        StringBuilder body = new StringBuilder("<html>");
        for (OrderItem item : order.getItems()) {
            body.append(item.getQuantity()).append(" × ").append(com.restaurant.utils.HtmlSafe.text(item.getItemName()));
            if (item.getSpecialInstructions() != null && !item.getSpecialInstructions().isBlank()) {
                body.append("<br>&nbsp;&nbsp;<i>").append(com.restaurant.utils.HtmlSafe.text(item.getSpecialInstructions())).append("</i>");
            }
            body.append("<br>");
        }
        body.append("</html>");
        JLabel items = new JLabel(body.toString());
        JPanel actions = new JPanel(new GridLayout(1, 3, 6, 6));
        actions.setOpaque(false);
        JButton pending = statusButton("Pending", UITheme.WARNING);
        JButton prep = statusButton("Preparing", UITheme.INFO);
        JButton ready = statusButton("Ready", UITheme.SUCCESS);
        pending.addActionListener(e -> setStatus(order, RestaurantOrder.PENDING));
        prep.addActionListener(e -> setStatus(order, RestaurantOrder.PREPARING));
        ready.addActionListener(e -> setStatus(order, RestaurantOrder.READY));
        actions.add(pending);
        actions.add(prep);
        actions.add(ready);
        card.add(head, BorderLayout.NORTH);
        card.add(items, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(280, 220));
        return card;
    }

    private JButton statusButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        return button;
    }

    private void setStatus(RestaurantOrder order, String status) {
        try {
            orderService.setKitchenStatus(order.getOrderId(), status);
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }
}

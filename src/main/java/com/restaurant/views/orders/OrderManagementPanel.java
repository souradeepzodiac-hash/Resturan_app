package com.restaurant.views.orders;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.reports.ReceiptFormatter;
import com.restaurant.reports.ReceiptPrinter;
import com.restaurant.services.OrderService;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class OrderManagementPanel extends JPanel implements MainFrame.Refreshable {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final OrderService orderService = new OrderService();
    private final JTextField search = UiComponents.field("Order ID / name");
    private final JTextField from = UiComponents.field("yyyy-MM-dd");
    private final JTextField to = UiComponents.field("yyyy-MM-dd");
    private final JComboBox<String> status = new JComboBox<>(new String[]{
            "All", "Pending", "Preparing", "Ready", "Completed", "Cancelled"});
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "Order", "Date", "Table", "Employee", "Customer", "Type", "Total", "Payment", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<RestaurantOrder> rows = new ArrayList<>();
    private int page = 0;
    private static final int PAGE_SIZE = 20;

    public OrderManagementPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel bar = UiComponents.toolbar();
        JButton find = UiComponents.primaryButton("Search");
        JButton reset = UiComponents.secondaryButton("Reset");
        JButton details = UiComponents.secondaryButton("View details");
        JButton cancel = UiComponents.dangerButton("Cancel order");
        JButton delete = UiComponents.dangerButton("Delete");
        JButton reprint = UiComponents.secondaryButton("Reprint receipt");
        find.addActionListener(e -> {
            page = 0;
            refresh();
        });
        reset.addActionListener(e -> {
            search.setText("");
            from.setText("");
            to.setText("");
            status.setSelectedIndex(0);
            page = 0;
            refresh();
        });
        details.addActionListener(e -> showDetails());
        cancel.addActionListener(e -> cancelOrder());
        delete.addActionListener(e -> deleteOrder());
        reprint.addActionListener(e -> reprint());
        bar.add(search);
        bar.add(UiComponents.labeled("From", from));
        bar.add(UiComponents.labeled("To", to));
        bar.add(status);
        bar.add(find);
        bar.add(reset);
        bar.add(details);
        bar.add(cancel);
        bar.add(delete);
        bar.add(reprint);
        add(bar, BorderLayout.NORTH);
        add(UiComponents.tablePane(table), BorderLayout.CENTER);
        JPanel pager = UiComponents.toolbar();
        JButton prev = UiComponents.secondaryButton("Previous");
        JButton next = UiComponents.secondaryButton("Next");
        prev.addActionListener(e -> {
            if (page > 0) {
                page--;
                renderPage();
            }
        });
        next.addActionListener(e -> {
            if ((page + 1) * PAGE_SIZE < rows.size()) {
                page++;
                renderPage();
            }
        });
        pager.add(prev);
        pager.add(next);
        add(pager, BorderLayout.SOUTH);
        refresh();
    }

    private RestaurantOrder selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            Dialogs.warn(this, "Select an order first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(view);
        int index = page * PAGE_SIZE + modelRow;
        return rows.get(index);
    }

    private void showDetails() {
        RestaurantOrder header = selected();
        if (header == null) {
            return;
        }
        RestaurantOrder order = orderService.require(header.getOrderId());
        JTextArea area = new JTextArea(ReceiptFormatter.format(order), 24, 48);
        area.setFont(UITheme.MONO);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), order.getOrderNumber(), JOptionPane.PLAIN_MESSAGE);
    }

    private void cancelOrder() {
        RestaurantOrder header = selected();
        if (header == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Cancellation reason");
        if (reason == null) {
            return;
        }
        try {
            orderService.cancel(header.getOrderId(), reason);
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void deleteOrder() {
        RestaurantOrder header = selected();
        if (header == null) {
            return;
        }
        if (!Dialogs.confirm(this, "Permanently delete " + header.getOrderNumber()
                + " and its payment records?")) {
            return;
        }
        try {
            orderService.deletePermanently(header.getOrderId());
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void reprint() {
        RestaurantOrder header = selected();
        if (header == null) {
            return;
        }
        try {
            RestaurantOrder order = orderService.require(header.getOrderId());
            ReceiptPrinter.print(order);
            ReceiptPrinter.save(order);
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        LocalDate fromDate = parse(from.getText());
        LocalDate toDate = parse(to.getText());
        rows = orderService.search(search.getText(), fromDate, toDate, String.valueOf(status.getSelectedItem()));
        renderPage();
    }

    private void renderPage() {
        model.setRowCount(0);
        String symbol = SettingsCache.currency();
        int start = page * PAGE_SIZE;
        int end = Math.min(rows.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            RestaurantOrder o = rows.get(i);
            model.addRow(new Object[]{
                    o.getOrderNumber(),
                    o.getOrderDate() == null ? "" : o.getOrderDate().format(DT),
                    o.getTableNumber() == null ? "-" : o.getTableNumber(),
                    o.getEmployeeName(),
                    o.getCustomerName() == null ? "-" : o.getCustomerName(),
                    o.getOrderType(),
                    Money.format(o.getTotalAmount(), symbol),
                    o.getPaymentStatus(),
                    o.getOrderStatus()
            });
        }
    }

    private LocalDate parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (Exception e) {
            Dialogs.warn(this, "Use dates in yyyy-MM-dd format.");
            return null;
        }
    }
}

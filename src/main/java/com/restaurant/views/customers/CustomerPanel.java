package com.restaurant.views.customers;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.Customer;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.services.CustomerService;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CustomerPanel extends JPanel implements MainFrame.Refreshable {
    private final CustomerService customerService = new CustomerService();
    private final JTextField search = UiComponents.field("Search customer");
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Name", "Phone", "Email", "Address", "Orders", "Spending", "Joined"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Customer> rows = List.of();

    public CustomerPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel bar = UiComponents.toolbar();
        JButton find = UiComponents.primaryButton("Search");
        JButton add = UiComponents.secondaryButton("Add");
        JButton edit = UiComponents.secondaryButton("Edit");
        JButton history = UiComponents.secondaryButton("Order history");
        JButton delete = UiComponents.dangerButton("Delete");
        JButton deleteAll = UiComponents.dangerButton("Delete all");
        find.addActionListener(e -> refresh());
        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> {
            Customer c = selected();
            if (c != null) {
                edit(c);
            }
        });
        history.addActionListener(e -> history());
        delete.addActionListener(e -> deleteSelected());
        deleteAll.addActionListener(e -> deleteAll());
        bar.add(search);
        bar.add(find);
        bar.add(add);
        bar.add(edit);
        bar.add(history);
        bar.add(delete);
        bar.add(deleteAll);
        add(bar, BorderLayout.NORTH);
        add(UiComponents.tablePane(table), BorderLayout.CENTER);
        refresh();
    }

    private Customer selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            Dialogs.warn(this, "Select a customer first.");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(view));
    }

    private void edit(Customer existing) {
        JTextField name = UiComponents.field("Full name");
        JTextField phone = UiComponents.field("Phone");
        JTextField email = UiComponents.field("Email");
        JTextField address = UiComponents.field("Address");
        if (existing != null) {
            name.setText(existing.getFullName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            address.setText(existing.getAddress());
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.add(UiComponents.labeled("Name", name));
        form.add(UiComponents.labeled("Phone", phone));
        form.add(UiComponents.labeled("Email", email));
        form.add(UiComponents.labeled("Address", address));
        if (JOptionPane.showConfirmDialog(this, form, existing == null ? "Add customer" : "Edit customer",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Customer c = existing == null ? new Customer() : existing;
            c.setFullName(name.getText());
            c.setPhone(phone.getText());
            c.setEmail(email.getText());
            c.setAddress(address.getText());
            customerService.save(c);
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void deleteSelected() {
        Customer c = selected();
        if (c == null) {
            return;
        }
        if (!Dialogs.confirm(this, "Delete " + c.getFullName()
                + " and all of their orders and payments?")) {
            return;
        }
        try {
            customerService.delete(c.getCustomerId());
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void deleteAll() {
        if (!Dialogs.confirm(this, "Delete ALL customers, orders and payments? This cannot be undone.")) {
            return;
        }
        try {
            customerService.deleteAllCustomersAndSales();
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void history() {
        Customer c = selected();
        if (c == null) {
            return;
        }
        List<RestaurantOrder> history = customerService.orderHistory(c.getCustomerId());
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (RestaurantOrder o : history) {
            sb.append(o.getOrderNumber()).append("  ")
                    .append(o.getOrderDate() == null ? "" : o.getOrderDate().format(fmt))
                    .append("  ").append(Money.format(o.getTotalAmount(), SettingsCache.currency()))
                    .append("  ").append(o.getOrderStatus()).append('\n');
        }
        if (sb.isEmpty()) {
            sb.append("No orders yet.");
        }
        JOptionPane.showMessageDialog(this, new JScrollPane(new javax.swing.JTextArea(sb.toString(), 16, 50)),
                c.getFullName() + " — history", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void refresh() {
        rows = customerService.search(search.getText());
        model.setRowCount(0);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Customer c : rows) {
            model.addRow(new Object[]{
                    c.getCustomerId(), c.getFullName(), c.getPhone(), c.getEmail(), c.getAddress(),
                    c.getTotalOrders(), Money.format(c.getTotalSpending(), SettingsCache.currency()),
                    c.getRegistrationDate() == null ? "" : c.getRegistrationDate().format(fmt)
            });
        }
    }
}

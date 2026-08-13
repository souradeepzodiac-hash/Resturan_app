package com.restaurant.views.pos;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.Customer;
import com.restaurant.models.DiningTable;
import com.restaurant.models.MenuCategory;
import com.restaurant.models.MenuItem;
import com.restaurant.models.OrderItem;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.services.CustomerService;
import com.restaurant.services.MenuService;
import com.restaurant.services.OrderService;
import com.restaurant.services.TableService;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;

public class PosPanel extends JPanel implements MainFrame.Refreshable {
    private final MenuService menuService = new MenuService();
    private final TableService tableService = new TableService();
    private final CustomerService customerService = new CustomerService();
    private final OrderService orderService = new OrderService();

    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{
            RestaurantOrder.DINE_IN, RestaurantOrder.TAKEAWAY, RestaurantOrder.DELIVERY});
    private final JComboBox<DiningTable> tableBox = new JComboBox<>();
    private final JComboBox<Customer> customerBox = new JComboBox<>();
    private final JTextField searchField = UiComponents.field("Search menu");
    private final JPanel categoryBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
    private final JPanel itemGrid = new JPanel(new GridLayout(0, 3, 10, 10));
    private final JPanel ticketLines = new JPanel(new GridLayout(0, 1, 4, 4));
    private final JLabel tableLabel = new JLabel("No table");
    private final JLabel subtotalLabel = new JLabel();
    private final JLabel taxLabel = new JLabel();
    private final JLabel discountLabel = new JLabel();
    private final JLabel totalLabel = new JLabel();
    private Integer selectedCategory;
    private RestaurantOrder order;

    public PosPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(topBar(), BorderLayout.NORTH);
        add(menuArea(), BorderLayout.CENTER);
        add(ticket(), BorderLayout.EAST);
        AppEvents.subscribe(AppEvents.MENU_CHANGED, p -> reloadMenu());
        AppEvents.subscribe(AppEvents.TABLE_CHANGED, p -> reloadTables());
        newOrder();
    }

    private JPanel topBar() {
        JPanel bar = UiComponents.card();
        JPanel row = UiComponents.toolbar();
        typeBox.addActionListener(e -> {
            boolean dine = RestaurantOrder.DINE_IN.equals(typeBox.getSelectedItem());
            tableBox.setEnabled(dine);
            if (order != null) {
                order.setOrderType(String.valueOf(typeBox.getSelectedItem()));
                if (!dine) {
                    order.setTableId(null);
                }
            }
            refreshTicket();
        });
        tableBox.addActionListener(e -> {
            DiningTable table = (DiningTable) tableBox.getSelectedItem();
            if (order == null) {
                return;
            }
            if (table != null && table.getTableId() > 0) {
                order.setTableId(table.getTableId());
                order.setTableNumber(table.getTableNumber());
            } else {
                order.setTableId(null);
                order.setTableNumber(null);
            }
            refreshTicket();
        });
        customerBox.addActionListener(e -> {
            Customer customer = (Customer) customerBox.getSelectedItem();
            if (order != null && customer != null && customer.getCustomerId() > 0) {
                order.setCustomerId(customer.getCustomerId());
                order.setCustomerName(customer.getFullName());
            } else if (order != null) {
                order.setCustomerId(null);
            }
        });
        JButton newCustomer = UiComponents.secondaryButton("New customer");
        newCustomer.addActionListener(e -> createCustomer());
        JButton newOrder = UiComponents.secondaryButton("New order");
        newOrder.addActionListener(e -> newOrder());
        searchField.setPreferredSize(new Dimension(220, 34));
        searchField.addActionListener(e -> reloadMenu());
        JButton search = UiComponents.secondaryButton("Search");
        search.addActionListener(e -> reloadMenu());
        row.add(UiComponents.labeled("Type", typeBox));
        row.add(UiComponents.labeled("Table", tableBox));
        row.add(UiComponents.labeled("Customer", customerBox));
        row.add(newCustomer);
        row.add(newOrder);
        row.add(searchField);
        row.add(search);
        bar.add(row, BorderLayout.CENTER);
        return bar;
    }

    private JPanel menuArea() {
        JPanel wrap = new JPanel(new BorderLayout(8, 8));
        wrap.setOpaque(false);
        categoryBar.setOpaque(false);
        wrap.add(new JScrollPane(categoryBar), BorderLayout.NORTH);
        itemGrid.setOpaque(false);
        JScrollPane scroll = new JScrollPane(itemGrid);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CONTENT_BG);
        wrap.add(scroll, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel ticket() {
        JPanel card = UiComponents.card();
        card.setPreferredSize(new Dimension(360, 600));
        tableLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        ticketLines.setOpaque(false);
        JScrollPane lines = new JScrollPane(ticketLines);
        lines.setBorder(BorderFactory.createEmptyBorder());
        JPanel totals = new JPanel(new GridLayout(0, 1, 4, 4));
        totals.setOpaque(false);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        totalLabel.setForeground(UITheme.ACCENT_DARK);
        totals.add(subtotalLabel);
        totals.add(taxLabel);
        totals.add(discountLabel);
        totals.add(totalLabel);
        JPanel actions = new JPanel(new GridLayout(0, 1, 6, 6));
        actions.setOpaque(false);
        JButton qty = UiComponents.secondaryButton("Change quantity");
        JButton note = UiComponents.secondaryButton("Special instructions");
        JButton disc = UiComponents.secondaryButton("Apply discount");
        JButton remove = UiComponents.secondaryButton("Remove item");
        JButton send = UiComponents.primaryButton("Send to kitchen");
        JButton cash = UiComponents.primaryButton("CASH");
        JButton cardBtn = UiComponents.primaryButton("CARD");
        JButton other = UiComponents.primaryButton("OTHER");
        cash.setBackground(UITheme.SUCCESS);
        cardBtn.setBackground(UITheme.INFO);
        other.setBackground(new Color(0x6D28D9));
        qty.addActionListener(e -> editQty());
        note.addActionListener(e -> editNote());
        disc.addActionListener(e -> editDiscount());
        remove.addActionListener(e -> removeSelected());
        send.addActionListener(e -> sendKitchen());
        cash.addActionListener(e -> pay("Cash"));
        cardBtn.addActionListener(e -> pay("Card"));
        other.addActionListener(e -> pay("Other"));
        JPanel payRow = new JPanel(new GridLayout(1, 3, 6, 6));
        payRow.setOpaque(false);
        payRow.add(cash);
        payRow.add(cardBtn);
        payRow.add(other);
        actions.add(qty);
        actions.add(note);
        actions.add(disc);
        actions.add(remove);
        actions.add(send);
        actions.add(payRow);
        card.add(tableLabel, BorderLayout.NORTH);
        card.add(lines, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(8, 8));
        south.setOpaque(false);
        south.add(totals, BorderLayout.NORTH);
        south.add(actions, BorderLayout.SOUTH);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private int selectedLine = -1;

    private void newOrder() {
        String type = String.valueOf(typeBox.getSelectedItem());
        DiningTable table = (DiningTable) tableBox.getSelectedItem();
        Integer tableId = table != null && table.getTableId() > 0 && RestaurantOrder.DINE_IN.equals(type)
                ? table.getTableId() : null;
        Customer customer = (Customer) customerBox.getSelectedItem();
        Integer customerId = customer != null && customer.getCustomerId() > 0 ? customer.getCustomerId() : null;
        order = orderService.createDraft(type, tableId, customerId);
        if (table != null) {
            order.setTableNumber(table.getTableNumber());
        }
        selectedLine = -1;
        refreshTicket();
    }

    private void reloadMenu() {
        categoryBar.removeAll();
        JButton all = chip("All", selectedCategory == null);
        all.addActionListener(e -> {
            selectedCategory = null;
            reloadMenu();
        });
        categoryBar.add(all);
        for (MenuCategory category : menuService.categories(true)) {
            JButton chip = chip(category.getCategoryName(), selectedCategory != null
                    && selectedCategory == category.getCategoryId());
            chip.addActionListener(e -> {
                selectedCategory = category.getCategoryId();
                reloadMenu();
            });
            categoryBar.add(chip);
        }
        itemGrid.removeAll();
        List<MenuItem> items = menuService.search(searchField.getText(), selectedCategory, true);
        for (MenuItem item : items) {
            itemGrid.add(itemCard(item));
        }
        categoryBar.revalidate();
        itemGrid.revalidate();
        itemGrid.repaint();
    }

    private JButton chip(String text, boolean on) {
        JButton button = new JButton(text);
        button.setBackground(on ? UITheme.ACCENT : Color.WHITE);
        button.setForeground(on ? Color.WHITE : UITheme.TEXT);
        button.setFocusPainted(false);
        return button;
    }

    private JPanel itemCard(MenuItem item) {
        JPanel card = UiComponents.card();
        JLabel name = new JLabel("<html><b>" + com.restaurant.utils.HtmlSafe.text(item.getItemName()) + "</b><br>" +
                Money.format(item.getPrice(), SettingsCache.currency()) + "</html>");
        JButton add = UiComponents.primaryButton("Add");
        add.setPreferredSize(new Dimension(80, 30));
        add.addActionListener(e -> {
            try {
                orderService.addItem(order, item.getItemId(), 1, null);
                refreshTicket();
            } catch (Exception ex) {
                Dialogs.handle(this, ex);
            }
        });
        card.add(name, BorderLayout.CENTER);
        card.add(add, BorderLayout.SOUTH);
        return card;
    }

    private void reloadTables() {
        DiningTable previous = (DiningTable) tableBox.getSelectedItem();
        DefaultComboBoxModel<DiningTable> model = new DefaultComboBoxModel<>();
        DiningTable none = new DiningTable();
        none.setTableId(0);
        none.setTableNumber("-");
        model.addElement(none);
        for (DiningTable table : tableService.all()) {
            model.addElement(table);
        }
        tableBox.setModel(model);
        if (previous != null) {
            tableBox.setSelectedItem(previous);
        }
        DefaultComboBoxModel<Customer> customers = new DefaultComboBoxModel<>();
        Customer walkIn = new Customer();
        walkIn.setCustomerId(0);
        walkIn.setFullName("Walk-in");
        customers.addElement(walkIn);
        for (Customer customer : customerService.search("")) {
            customers.addElement(customer);
        }
        customerBox.setModel(customers);
    }

    private void refreshTicket() {
        ticketLines.removeAll();
        if (order.getTableNumber() != null && order.getTableId() != null) {
            tableLabel.setText("Table " + order.getTableNumber());
        } else {
            tableLabel.setText(order.getOrderType());
        }
        List<OrderItem> items = order.getItems();
        for (int i = 0; i < items.size(); i++) {
            OrderItem item = items.get(i);
            int index = i;
            JButton line = new JButton(item.getItemName() + "   x" + item.getQuantity()
                    + "    " + Money.format(item.getLineTotal(), SettingsCache.currency()));
            line.setHorizontalAlignment(JButton.LEFT);
            line.setBackground(index == selectedLine ? new Color(0xFEF3C7) : Color.WHITE);
            line.addActionListener(e -> {
                selectedLine = index;
                refreshTicket();
            });
            ticketLines.add(line);
        }
        String s = SettingsCache.currency();
        subtotalLabel.setText("Subtotal          " + Money.format(order.getSubtotal(), s));
        taxLabel.setText("GST               " + Money.format(order.getTaxAmount(), s));
        discountLabel.setText("Discount          " + Money.format(order.getDiscountAmount(), s));
        totalLabel.setText("TOTAL             " + Money.format(order.getTotalAmount(), s));
        ticketLines.revalidate();
        ticketLines.repaint();
    }

    private void editQty() {
        if (!hasSelection()) {
            return;
        }
        String value = JOptionPane.showInputDialog(this, "Quantity",
                order.getItems().get(selectedLine).getQuantity());
        if (value == null) {
            return;
        }
        try {
            orderService.changeQuantity(order, selectedLine, Integer.parseInt(value.trim()));
            refreshTicket();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void editNote() {
        if (!hasSelection()) {
            return;
        }
        String value = JOptionPane.showInputDialog(this, "Special instructions",
                order.getItems().get(selectedLine).getSpecialInstructions());
        if (value == null) {
            return;
        }
        order.getItems().get(selectedLine).setSpecialInstructions(value);
        refreshTicket();
    }

    private void editDiscount() {
        String value = JOptionPane.showInputDialog(this, "Discount amount (or percent, e.g. 10%)",
                order.getDiscountValue() == null ? "0" : order.getDiscountValue().toPlainString());
        if (value == null) {
            return;
        }
        try {
            boolean percent = value.trim().endsWith("%");
            String raw = value.replace("%", "").trim();
            orderService.applyDiscount(order, new BigDecimal(raw), percent);
            refreshTicket();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void removeSelected() {
        if (!hasSelection()) {
            return;
        }
        orderService.removeItem(order, selectedLine);
        selectedLine = -1;
        refreshTicket();
    }

    private boolean hasSelection() {
        if (selectedLine < 0 || selectedLine >= order.getItems().size()) {
            Dialogs.warn(this, "Select an item on the ticket first.");
            return false;
        }
        return true;
    }

    private void sendKitchen() {
        try {
            applyHeader();
            order = orderService.sendToKitchen(order);
            Dialogs.info(this, "Order " + order.getOrderNumber() + " was sent to the kitchen.");
            refreshTicket();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void pay(String method) {
        try {
            applyHeader();
            if (order.getOrderId() == 0) {
                order = orderService.sendToKitchen(order);
            } else {
                orderService.recalculate(order);
                order = orderService.sendToKitchen(order);
            }
            Frame frame = (Frame) SwingUtilities.getWindowAncestor(this);
            if ("Cash".equals(method) || "Card".equals(method) || "Other".equals(method)) {
                PaymentDialog dialog = new PaymentDialog(frame, order, orderService, method);
                dialog.setVisible(true);
                if (dialog.getCompleted() != null) {
                    newOrder();
                }
            }
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void applyHeader() {
        order.setOrderType(String.valueOf(typeBox.getSelectedItem()));
        DiningTable table = (DiningTable) tableBox.getSelectedItem();
        if (RestaurantOrder.DINE_IN.equals(order.getOrderType()) && table != null && table.getTableId() > 0) {
            order.setTableId(table.getTableId());
            order.setTableNumber(table.getTableNumber());
        } else if (!RestaurantOrder.DINE_IN.equals(order.getOrderType())) {
            order.setTableId(null);
        }
        Customer customer = (Customer) customerBox.getSelectedItem();
        if (customer != null && customer.getCustomerId() > 0) {
            order.setCustomerId(customer.getCustomerId());
        }
    }

    private void createCustomer() {
        JTextField name = UiComponents.field("Full name");
        JTextField phone = UiComponents.field("Phone");
        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(UiComponents.labeled("Name", name));
        form.add(UiComponents.labeled("Phone", phone));
        int ok = JOptionPane.showConfirmDialog(this, form, "New customer", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Customer customer = new Customer();
            customer.setFullName(name.getText());
            customer.setPhone(phone.getText());
            int id = customerService.save(customer);
            reloadTables();
            for (int i = 0; i < customerBox.getItemCount(); i++) {
                if (customerBox.getItemAt(i).getCustomerId() == id) {
                    customerBox.setSelectedIndex(i);
                    break;
                }
            }
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        reloadTables();
        reloadMenu();
        if (order == null) {
            newOrder();
        } else {
            refreshTicket();
        }
    }
}

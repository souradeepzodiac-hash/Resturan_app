package com.restaurant.views.menu;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.MenuCategory;
import com.restaurant.models.MenuItem;
import com.restaurant.services.MenuService;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;

public class MenuManagementPanel extends JPanel implements MainFrame.Refreshable {
    private final MenuService menuService = new MenuService();
    private final JTextField search = UiComponents.field("Search item");
    private final JComboBox<MenuCategory> categoryFilter = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Code", "Name", "Category", "Price", "Cost", "Available", "Prep", "Tax"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<MenuItem> rows = List.of();

    public MenuManagementPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel bar = UiComponents.toolbar();
        JButton find = UiComponents.secondaryButton("Search");
        JButton add = UiComponents.primaryButton("Add item");
        JButton edit = UiComponents.secondaryButton("Edit");
        JButton toggle = UiComponents.secondaryButton("Enable / disable");
        JButton delete = UiComponents.dangerButton("Delete");
        find.addActionListener(e -> refresh());
        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> {
            MenuItem item = selected();
            if (item != null) {
                edit(item);
            }
        });
        toggle.addActionListener(e -> {
            MenuItem item = selected();
            if (item != null) {
                menuService.setAvailable(item.getItemId(), !item.isAvailable());
                refresh();
            }
        });
        delete.addActionListener(e -> {
            MenuItem item = selected();
            if (item != null && Dialogs.confirm(this, "Hide " + item.getItemName() + " from the menu?")) {
                menuService.delete(item.getItemId());
                refresh();
            }
        });
        bar.add(search);
        bar.add(categoryFilter);
        bar.add(find);
        bar.add(add);
        bar.add(edit);
        bar.add(toggle);
        bar.add(delete);
        add(bar, BorderLayout.NORTH);
        add(UiComponents.tablePane(table), BorderLayout.CENTER);
        refresh();
    }

    private MenuItem selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            Dialogs.warn(this, "Select a menu item first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(view);
        return rows.get(modelRow);
    }

    private void edit(MenuItem existing) {
        JTextField code = UiComponents.field("Item ID");
        JTextField name = UiComponents.field("Name");
        JComboBox<MenuCategory> category = new JComboBox<>(menuService.categories(true).toArray(new MenuCategory[0]));
        JTextArea desc = new JTextArea(3, 20);
        JTextField price = UiComponents.field("0.00");
        JTextField cost = UiComponents.field("0.00");
        JTextField prep = UiComponents.field("10");
        JTextField tax = UiComponents.field("Standard");
        JCheckBox available = new JCheckBox("Available", true);
        if (existing != null) {
            code.setText(existing.getItemCode());
            name.setText(existing.getItemName());
            desc.setText(existing.getDescription());
            price.setText(existing.getPrice().toPlainString());
            cost.setText(existing.getCostPrice().toPlainString());
            prep.setText(String.valueOf(existing.getPrepTimeMinutes()));
            tax.setText(existing.getTaxCategory());
            available.setSelected(existing.isAvailable());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(UiComponents.labeled("Item ID", code));
        form.add(UiComponents.labeled("Name", name));
        form.add(UiComponents.labeled("Category", category));
        form.add(UiComponents.labeled("Price", price));
        form.add(UiComponents.labeled("Cost price", cost));
        form.add(UiComponents.labeled("Prep minutes", prep));
        form.add(UiComponents.labeled("Tax category", tax));
        form.add(available);
        JPanel wrap = new JPanel(new BorderLayout(8, 8));
        wrap.add(form, BorderLayout.NORTH);
        wrap.add(new JScrollPane(desc), BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, wrap, existing == null ? "Add item" : "Edit item",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            MenuItem item = existing == null ? new MenuItem() : existing;
            item.setItemCode(code.getText());
            item.setItemName(name.getText());
            MenuCategory cat = (MenuCategory) category.getSelectedItem();
            item.setCategoryId(cat == null ? 0 : cat.getCategoryId());
            item.setDescription(desc.getText());
            item.setPrice(new BigDecimal(price.getText().trim()));
            item.setCostPrice(new BigDecimal(cost.getText().trim()));
            item.setPrepTimeMinutes(Integer.parseInt(prep.getText().trim()));
            item.setTaxCategory(tax.getText());
            item.setAvailable(available.isSelected());
            menuService.save(item);
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        MenuCategory previous = (MenuCategory) categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        MenuCategory all = new MenuCategory();
        all.setCategoryId(0);
        all.setCategoryName("All categories");
        categoryFilter.addItem(all);
        menuService.categories(true).forEach(categoryFilter::addItem);
        if (previous != null) {
            categoryFilter.setSelectedItem(previous);
        }
        MenuCategory selected = (MenuCategory) categoryFilter.getSelectedItem();
        Integer catId = selected == null || selected.getCategoryId() == 0 ? null : selected.getCategoryId();
        rows = menuService.search(search.getText(), catId, false);
        model.setRowCount(0);
        String symbol = SettingsCache.currency();
        for (MenuItem item : rows) {
            model.addRow(new Object[]{
                    item.getItemId(), item.getItemCode(), item.getItemName(), item.getCategoryName(),
                    Money.format(item.getPrice(), symbol), Money.format(item.getCostPrice(), symbol),
                    item.isAvailable() ? "Yes" : "No", item.getPrepTimeMinutes() + " min", item.getTaxCategory()
            });
        }
    }
}

package com.restaurant.views.inventory;

import com.restaurant.models.InventoryItem;
import com.restaurant.services.InventoryService;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;

public class InventoryPanel extends JPanel implements MainFrame.Refreshable {
    private final InventoryService inventoryService = new InventoryService();
    private final JTextField search = UiComponents.field("Search ingredient");
    private final JCheckBox lowOnly = new JCheckBox("Low stock only");
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Ingredient", "Category", "Qty", "Unit", "Min", "Supplier", "Cost", "Alert"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<InventoryItem> rows = List.of();

    public InventoryPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel bar = UiComponents.toolbar();
        JButton find = UiComponents.primaryButton("Search");
        JButton add = UiComponents.secondaryButton("Add");
        JButton edit = UiComponents.secondaryButton("Edit");
        JButton stockIn = UiComponents.secondaryButton("Add stock");
        JButton stockOut = UiComponents.secondaryButton("Remove stock");
        JButton delete = UiComponents.dangerButton("Delete");
        find.addActionListener(e -> refresh());
        lowOnly.setOpaque(false);
        lowOnly.addActionListener(e -> refresh());
        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> {
            InventoryItem item = selected();
            if (item != null) {
                edit(item);
            }
        });
        stockIn.addActionListener(e -> adjust(true));
        stockOut.addActionListener(e -> adjust(false));
        delete.addActionListener(e -> {
            InventoryItem item = selected();
            if (item != null && Dialogs.confirm(this, "Delete " + item.getIngredientName() + "?")) {
                inventoryService.delete(item.getInventoryId());
                refresh();
            }
        });
        bar.add(search);
        bar.add(lowOnly);
        bar.add(find);
        bar.add(add);
        bar.add(edit);
        bar.add(stockIn);
        bar.add(stockOut);
        bar.add(delete);
        add(bar, BorderLayout.NORTH);
        add(UiComponents.tablePane(table), BorderLayout.CENTER);
        refresh();
    }

    private InventoryItem selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            Dialogs.warn(this, "Select an inventory item first.");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(view));
    }

    private void edit(InventoryItem existing) {
        JTextField name = UiComponents.field("Ingredient");
        JTextField category = UiComponents.field("Category");
        JTextField qty = UiComponents.field("0");
        JTextField unit = UiComponents.field("kg");
        JTextField min = UiComponents.field("0");
        JTextField cost = UiComponents.field("0");
        JCheckBox allowNeg = new JCheckBox("Allow negative (admin override)");
        if (existing != null) {
            name.setText(existing.getIngredientName());
            category.setText(existing.getCategoryName());
            qty.setText(existing.getCurrentQuantity().toPlainString());
            unit.setText(existing.getUnitName());
            min.setText(existing.getMinimumStock().toPlainString());
            cost.setText(existing.getCostPerUnit().toPlainString());
            allowNeg.setSelected(existing.isAllowNegative());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(UiComponents.labeled("Name", name));
        form.add(UiComponents.labeled("Category", category));
        form.add(UiComponents.labeled("Quantity", qty));
        form.add(UiComponents.labeled("Unit", unit));
        form.add(UiComponents.labeled("Minimum", min));
        form.add(UiComponents.labeled("Cost / unit", cost));
        if (com.restaurant.security.SessionContext.getRole().isAdmin()) {
            form.add(allowNeg);
        } else {
            allowNeg.setSelected(existing != null && existing.isAllowNegative());
        }
        if (JOptionPane.showConfirmDialog(this, form, existing == null ? "Add inventory" : "Edit inventory",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            InventoryItem item = existing == null ? new InventoryItem() : existing;
            item.setIngredientName(name.getText());
            item.setCategoryName(category.getText());
            item.setCurrentQuantity(new BigDecimal(qty.getText().trim()));
            item.setUnitName(unit.getText());
            item.setMinimumStock(new BigDecimal(min.getText().trim()));
            item.setCostPerUnit(new BigDecimal(cost.getText().trim()));
            item.setAllowNegative(allowNeg.isSelected());
            inventoryService.save(item);
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void adjust(boolean add) {
        InventoryItem item = selected();
        if (item == null) {
            return;
        }
        String value = JOptionPane.showInputDialog(this, add ? "Quantity to add" : "Quantity to remove");
        if (value == null) {
            return;
        }
        try {
            BigDecimal qty = new BigDecimal(value.trim());
            if (add) {
                inventoryService.addStock(item.getInventoryId(), qty, "Manual stock in");
            } else {
                inventoryService.removeStock(item.getInventoryId(), qty, "Manual stock out");
            }
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        rows = inventoryService.search(search.getText(), lowOnly.isSelected());
        model.setRowCount(0);
        for (InventoryItem item : rows) {
            model.addRow(new Object[]{
                    item.getInventoryId(), item.getIngredientName(), item.getCategoryName(),
                    item.getCurrentQuantity(), item.getUnitName(), item.getMinimumStock(),
                    item.getSupplierName(), item.getCostPerUnit(),
                    item.isLowStock() ? "LOW STOCK" : ""
            });
        }
    }
}

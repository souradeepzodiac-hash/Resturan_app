package com.restaurant.views.tables;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.DiningTable;
import com.restaurant.services.TableService;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

public class TableManagementPanel extends JPanel implements MainFrame.Refreshable {
    private final TableService tableService = new TableService();
    private final JPanel grid = new JPanel(new GridLayout(0, 4, 12, 12));

    public TableManagementPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel legend = UiComponents.toolbar();
        legend.add(chip("Available", UITheme.TABLE_AVAILABLE));
        legend.add(chip("Occupied", UITheme.TABLE_OCCUPIED));
        legend.add(chip("Reserved", UITheme.TABLE_RESERVED));
        legend.add(chip("Cleaning", UITheme.TABLE_CLEANING));
        add(legend, BorderLayout.NORTH);
        grid.setOpaque(false);
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
        AppEvents.subscribe(AppEvents.TABLE_CHANGED, p -> refresh());
        AppEvents.subscribe(AppEvents.ORDER_CHANGED, p -> refresh());
        refresh();
    }

    private JLabel chip(String text, Color color) {
        JLabel label = new JLabel("  " + text + "  ");
        label.setOpaque(true);
        label.setBackground(color);
        label.setForeground(Color.WHITE);
        label.setFont(UITheme.SMALL);
        return label;
    }

    @Override
    public void refresh() {
        grid.removeAll();
        List<DiningTable> tables = tableService.all();
        for (DiningTable table : tables) {
            grid.add(card(table));
        }
        grid.revalidate();
        grid.repaint();
    }

    private JPanel card(DiningTable table) {
        JPanel card = UiComponents.card();
        Color color = UITheme.statusColor(table.getTableStatus());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 3),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        JLabel number = new JLabel("Table " + table.getTableNumber());
        number.setFont(new Font("Segoe UI", Font.BOLD, 18));
        JLabel meta = new JLabel("<html>Seats " + table.getCapacity()
                + "<br>Status: <b>" + table.getTableStatus() + "</b><br>"
                + (table.getCurrentOrderNumber() == null ? "No order"
                : table.getCurrentOrderNumber() + " · " + Money.format(table.getCurrentTotal(), SettingsCache.currency()))
                + "<br>" + (table.getLocationNote() == null ? "" : table.getLocationNote())
                + "</html>");
        JButton open = UiComponents.secondaryButton("Actions");
        open.addActionListener(e -> actions(table));
        card.add(number, BorderLayout.NORTH);
        card.add(meta, BorderLayout.CENTER);
        card.add(open, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(200, 180));
        return card;
    }

    private void actions(DiningTable table) {
        String[] options = {"Mark available", "Mark reserved", "Mark cleaning", "Close table",
                "Move order", "Merge tables", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this, "Table " + table.getTableNumber(),
                "Table actions", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);
        try {
            switch (choice) {
                case 0 -> tableService.markStatus(table.getTableId(), DiningTable.AVAILABLE);
                case 1 -> tableService.markStatus(table.getTableId(), DiningTable.RESERVED);
                case 2 -> tableService.markStatus(table.getTableId(), DiningTable.CLEANING);
                case 3 -> tableService.closeTable(table.getTableId());
                case 4 -> move(table);
                case 5 -> merge(table);
                default -> {
                }
            }
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void move(DiningTable from) {
        JComboBox<DiningTable> dest = new JComboBox<>(tableService.all().toArray(new DiningTable[0]));
        if (JOptionPane.showConfirmDialog(this, dest, "Move to table", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        DiningTable to = (DiningTable) dest.getSelectedItem();
        if (to != null) {
            tableService.moveOrder(from.getTableId(), to.getTableId());
        }
    }

    private void merge(DiningTable source) {
        JComboBox<DiningTable> dest = new JComboBox<>(tableService.all().toArray(new DiningTable[0]));
        if (JOptionPane.showConfirmDialog(this, dest, "Merge into table", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        DiningTable to = (DiningTable) dest.getSelectedItem();
        if (to != null) {
            tableService.mergeTables(source.getTableId(), to.getTableId());
        }
    }
}

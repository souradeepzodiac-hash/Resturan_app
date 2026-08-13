package com.restaurant.views.common;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

public final class UiComponents {
    private UiComponents() {
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(UITheme.ACCENT);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, "roundRect");
        button.setPreferredSize(new Dimension(140, 36));
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(Color.WHITE);
        button.setForeground(UITheme.TEXT);
        button.setFont(UITheme.BODY);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton dangerButton(String text) {
        JButton button = primaryButton(text);
        button.setBackground(UITheme.DANGER);
        return button;
    }

    public static JTextField field(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.setPreferredSize(new Dimension(180, 34));
        return field;
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UITheme.TITLE);
        label.setForeground(UITheme.TEXT);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UITheme.SMALL);
        label.setForeground(UITheme.MUTED);
        return label;
    }

    public static JPanel card() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UITheme.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.LINE),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        return panel;
    }

    public static JPanel toolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        return bar;
    }

    public static JScrollPane tablePane(JTable table) {
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setFont(UITheme.BODY);
        table.setSelectionBackground(new Color(0xFEF3C7));
        table.setSelectionForeground(UITheme.TEXT);
        table.setGridColor(UITheme.LINE);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(new Color(0xF8FAFC));
        header.setForeground(UITheme.MUTED);
        header.setReorderingAllowed(false);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        table.setDefaultRenderer(Object.class, renderer);
    }

    public static JPanel labeled(String label, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UITheme.SMALL);
        l.setForeground(UITheme.MUTED);
        panel.add(l, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    public static JPanel formGrid(int rows, int cols) {
        JPanel grid = new JPanel(new GridLayout(rows, cols, 12, 12));
        grid.setOpaque(false);
        return grid;
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        combo.setPreferredSize(new Dimension(160, 34));
        return combo;
    }
}

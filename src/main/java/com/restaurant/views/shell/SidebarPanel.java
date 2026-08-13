package com.restaurant.views.shell;

import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.views.common.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class SidebarPanel extends JPanel {
    private final Map<AppModule, JButton> buttons = new LinkedHashMap<>();

    public SidebarPanel(Consumer<AppModule> navigator, Runnable logout) {
        setPreferredSize(new Dimension(232, 800));
        setBackground(UITheme.SIDEBAR);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));

        JPanel brand = new JPanel(new GridLayout(2, 1));
        brand.setOpaque(false);
        JLabel mark = new JLabel("THE GOLDEN FORK");
        mark.setForeground(UITheme.ACCENT);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel sub = new JLabel("Restaurant Suite");
        sub.setForeground(new Color(0x94A3B8));
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        brand.add(mark);
        brand.add(sub);
        add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 4));
        nav.setOpaque(false);
        nav.setBorder(BorderFactory.createEmptyBorder(24, 0, 0, 0));
        for (AppModule module : visibleModules()) {
            if (!SessionContext.canAccess(module)) {
                continue;
            }
            JButton button = navButton(module.getTitle());
            button.addActionListener(e -> navigator.accept(module));
            buttons.put(module, button);
            nav.add(button);
        }
        add(nav, BorderLayout.CENTER);

        JButton out = navButton("Logout");
        out.setForeground(new Color(0xFCA5A5));
        out.addActionListener(e -> logout.run());
        add(out, BorderLayout.SOUTH);
    }

    public void setActive(AppModule module) {
        buttons.forEach((key, button) -> {
            boolean on = key == module;
            button.setBackground(on ? UITheme.SIDEBAR_ACTIVE : UITheme.SIDEBAR);
            button.setForeground(on ? Color.WHITE : new Color(0xCBD5E1));
        });
    }

    private JButton navButton(String text) {
        JButton button = new JButton(text);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBackground(UITheme.SIDEBAR);
        button.setForeground(new Color(0xCBD5E1));
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        return button;
    }

    private AppModule[] visibleModules() {
        return new AppModule[]{
                AppModule.DASHBOARD, AppModule.POS, AppModule.KITCHEN, AppModule.ORDERS,
                AppModule.TABLES, AppModule.MENU, AppModule.INVENTORY, AppModule.CUSTOMERS,
                AppModule.EMPLOYEES, AppModule.REPORTS, AppModule.SETTINGS
        };
    }
}

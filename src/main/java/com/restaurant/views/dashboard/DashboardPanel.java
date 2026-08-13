package com.restaurant.views.dashboard;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.InventoryItem;
import com.restaurant.services.DashboardService;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.Money;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

public class DashboardPanel extends JPanel implements MainFrame.Refreshable {
    private final DashboardService service = new DashboardService();
    private final JLabel[] stats = new JLabel[7];
    private final JPanel lowStock = new JPanel(new GridLayout(0, 1, 4, 4));
    private final ChartPanel daily = new ChartPanel("Daily sales", ChartPanel.Kind.BAR);
    private final ChartPanel weekly = new ChartPanel("This week", ChartPanel.Kind.LINE);
    private final ChartPanel monthly = new ChartPanel("This month", ChartPanel.Kind.BAR);
    private final ChartPanel topItems = new ChartPanel("Top selling items", ChartPanel.Kind.BAR);

    public DashboardPanel() {
        setLayout(new BorderLayout(16, 16));
        setBackground(UITheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(statRow(), BorderLayout.NORTH);
        JPanel charts = new JPanel(new GridLayout(2, 2, 12, 12));
        charts.setOpaque(false);
        daily.setPreferredSize(new Dimension(300, 220));
        weekly.setPreferredSize(new Dimension(300, 220));
        monthly.setPreferredSize(new Dimension(300, 220));
        topItems.setPreferredSize(new Dimension(300, 220));
        charts.add(wrap(daily));
        charts.add(wrap(weekly));
        charts.add(wrap(monthly));
        charts.add(wrap(topItems));
        add(charts, BorderLayout.CENTER);
        JPanel side = UiComponents.card();
        side.add(UiComponents.heading("Low stock"), BorderLayout.NORTH);
        lowStock.setOpaque(false);
        side.add(new JScrollPane(lowStock), BorderLayout.CENTER);
        side.setPreferredSize(new Dimension(260, 200));
        add(side, BorderLayout.EAST);
        AppEvents.subscribe(AppEvents.ORDER_CHANGED, p -> refresh());
        AppEvents.subscribe(AppEvents.INVENTORY_CHANGED, p -> refresh());
        AppEvents.subscribe(AppEvents.TABLE_CHANGED, p -> refresh());
        refresh();
    }

    private JPanel wrap(JPanel inner) {
        JPanel card = UiComponents.card();
        card.add(inner, BorderLayout.CENTER);
        return card;
    }

    private JPanel statRow() {
        String[] titles = {"Today's sales", "Today's orders", "Pending", "Completed", "Cancelled",
                "Occupied tables", "Available tables"};
        Color[] colors = {UITheme.ACCENT, UITheme.INFO, UITheme.WARNING, UITheme.SUCCESS, UITheme.DANGER,
                UITheme.TABLE_OCCUPIED, UITheme.TABLE_AVAILABLE};
        JPanel row = new JPanel(new GridLayout(1, titles.length, 10, 10));
        row.setOpaque(false);
        for (int i = 0; i < titles.length; i++) {
            JPanel card = UiComponents.card();
            JLabel value = new JLabel("0", SwingConstants.LEFT);
            value.setFont(new Font("Segoe UI", Font.BOLD, 20));
            value.setForeground(colors[i]);
            stats[i] = value;
            card.add(UiComponents.muted(titles[i]), BorderLayout.NORTH);
            card.add(value, BorderLayout.CENTER);
            row.add(card);
        }
        return row;
    }

    @Override
    public void refresh() {
        DashboardService.Snapshot snap = service.load();
        String symbol = SettingsCache.currency();
        stats[0].setText(Money.format(snap.todaySales(), symbol));
        stats[1].setText(String.valueOf(snap.todayOrders()));
        stats[2].setText(String.valueOf(snap.pending()));
        stats[3].setText(String.valueOf(snap.completed()));
        stats[4].setText(String.valueOf(snap.cancelled()));
        stats[5].setText(String.valueOf(snap.occupiedTables()));
        stats[6].setText(String.valueOf(snap.availableTables()));
        daily.setDailySales(snap.dailySales());
        weekly.setDailySales(snap.weeklySales());
        monthly.setDailySales(snap.monthlySales());
        topItems.setNamed(snap.bestSellers());
        lowStock.removeAll();
        if (snap.lowStock().isEmpty()) {
            lowStock.add(UiComponents.muted("All ingredients are above minimum."));
        } else {
            for (InventoryItem item : snap.lowStock()) {
                JLabel label = new JLabel(item.getIngredientName() + "  ·  "
                        + item.getCurrentQuantity() + " " + item.getUnitName());
                label.setForeground(UITheme.DANGER);
                lowStock.add(label);
            }
        }
        lowStock.revalidate();
        lowStock.repaint();
    }
}

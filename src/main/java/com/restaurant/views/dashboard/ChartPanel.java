package com.restaurant.views.dashboard;

import com.restaurant.utils.Money;
import com.restaurant.views.common.UITheme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ChartPanel extends JPanel {
    public enum Kind { BAR, LINE }

    private final String title;
    private final Kind kind;
    private List<String> labels = new ArrayList<>();
    private List<Double> values = new ArrayList<>();

    public ChartPanel(String title, Kind kind) {
        this.title = title;
        this.kind = kind;
        setBackground(Color.WHITE);
        setOpaque(true);
    }

    public void setData(List<String> labels, List<Double> values) {
        this.labels = labels;
        this.values = values;
        repaint();
    }

    public void setDailySales(List<Object[]> rows) {
        List<String> nextLabels = new ArrayList<>();
        List<Double> nextValues = new ArrayList<>();
        for (Object[] row : rows) {
            LocalDate day = (LocalDate) row[0];
            nextLabels.add(day.getMonthValue() + "/" + day.getDayOfMonth());
            nextValues.add(((BigDecimal) row[1]).doubleValue());
        }
        setData(nextLabels, nextValues);
    }

    public void setNamed(List<Object[]> rows) {
        List<String> nextLabels = new ArrayList<>();
        List<Double> nextValues = new ArrayList<>();
        for (Object[] row : rows) {
            nextLabels.add(String.valueOf(row[0]));
            Object second = row[1];
            nextValues.add(second instanceof Number n ? n.doubleValue() : 0.0);
        }
        setData(nextLabels, nextValues);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(UITheme.TEXT);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.drawString(title, 12, 20);
        int left = 40;
        int top = 36;
        int width = getWidth() - 52;
        int height = getHeight() - 64;
        g2.setColor(UITheme.LINE);
        g2.drawLine(left, top + height, left + width, top + height);
        if (values.isEmpty()) {
            g2.setColor(UITheme.MUTED);
            g2.drawString("No data yet", left + 8, top + height / 2);
            g2.dispose();
            return;
        }
        double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(1);
        if (max <= 0) {
            max = 1;
        }
        int n = values.size();
        int gap = 10;
        int barW = Math.max(10, (width / n) - gap);
        for (int i = 0; i < n; i++) {
            int x = left + i * (width / n) + 4;
            int h = (int) ((values.get(i) / max) * (height - 8));
            int y = top + height - h;
            if (kind == Kind.BAR) {
                g2.setColor(i % 2 == 0 ? UITheme.ACCENT : new Color(0x1E3A5F));
                g2.fillRoundRect(x, y, barW, Math.max(h, 2), 6, 6);
            } else if (i > 0) {
                int prevX = left + (i - 1) * (width / n) + barW / 2;
                int prevH = (int) ((values.get(i - 1) / max) * (height - 8));
                int prevY = top + height - prevH;
                g2.setColor(UITheme.ACCENT);
                g2.drawLine(prevX, prevY, x + barW / 2, y);
            }
            g2.setColor(UITheme.MUTED);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            String label = i < labels.size() ? labels.get(i) : "";
            if (label.length() > 10) {
                label = label.substring(0, 9) + "…";
            }
            g2.drawString(label, x, top + height + 14);
        }
        g2.setColor(UITheme.MUTED);
        g2.drawString(Money.format(max, "$"), left, top + 10);
        g2.dispose();
    }
}

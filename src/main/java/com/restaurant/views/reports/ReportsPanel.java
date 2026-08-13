package com.restaurant.views.reports;

import com.restaurant.config.SettingsCache;
import com.restaurant.models.InventoryItem;
import com.restaurant.models.InventoryTransaction;
import com.restaurant.reports.ExportService;
import com.restaurant.security.SessionContext;
import com.restaurant.services.ReportService;
import com.restaurant.utils.Money;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportsPanel extends JPanel implements MainFrame.Refreshable {
    private final ReportService reportService = new ReportService();
    private final JComboBox<String> type = new JComboBox<>(new String[]{
            "Sales report", "Order report", "Product report", "Payment report", "Inventory report"});
    private final JTextField from = UiComponents.field("yyyy-MM-dd");
    private final JTextField to = UiComponents.field("yyyy-MM-dd");
    private final JTextArea output = new JTextArea();
    private List<String> lastLines = new ArrayList<>();
    private List<String[]> lastCsv = new ArrayList<>();

    public ReportsPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        if (!SessionContext.getRole().canViewFullReports()) {
            type.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"Sales report", "Payment report"}));
        }
        from.setText(LocalDate.now().toString());
        to.setText(LocalDate.now().toString());
        JPanel bar = UiComponents.toolbar();
        JButton run = UiComponents.primaryButton("Run report");
        JButton print = UiComponents.secondaryButton("Print");
        JButton pdf = UiComponents.secondaryButton("Export PDF");
        JButton csv = UiComponents.secondaryButton("Export CSV");
        run.addActionListener(e -> run());
        print.addActionListener(e -> ExportService.printLines("Restaurant report", lastLines));
        pdf.addActionListener(e -> {
            Path file = ExportService.exportPdf(String.valueOf(type.getSelectedItem()), lastLines);
            Dialogs.info(this, "Saved to " + file);
        });
        csv.addActionListener(e -> {
            Path file = ExportService.exportCsv(String.valueOf(type.getSelectedItem()), lastCsv);
            Dialogs.info(this, "Saved to " + file);
        });
        bar.add(type);
        bar.add(UiComponents.labeled("From", from));
        bar.add(UiComponents.labeled("To", to));
        bar.add(run);
        bar.add(print);
        bar.add(pdf);
        bar.add(csv);
        add(bar, BorderLayout.NORTH);
        output.setFont(UITheme.MONO);
        output.setEditable(false);
        add(new JScrollPane(output), BorderLayout.CENTER);
        run();
    }

    private void run() {
        try {
            LocalDate start = LocalDate.parse(from.getText().trim());
            LocalDate end = LocalDate.parse(to.getText().trim());
            String selected = String.valueOf(type.getSelectedItem());
            lastLines = new ArrayList<>();
            lastCsv = new ArrayList<>();
            String symbol = SettingsCache.currency();
            lastLines.add(SettingsCache.restaurantName());
            lastLines.add(selected + "  " + start + " to " + end);
            lastLines.add("");
            switch (selected) {
                case "Sales report" -> {
                    ReportService.SalesSummary s = reportService.sales(start, end);
                    lastLines.add("Total sales: " + Money.format(s.total(), symbol));
                    lastLines.add("Paid orders: " + s.orders());
                    lastCsv.add(new String[]{"Date", "Sales", "Orders"});
                    for (Object[] row : s.dailyRows()) {
                        lastLines.add(row[0] + "  " + Money.format((BigDecimal) row[1], symbol) + "  orders " + row[2]);
                        lastCsv.add(new String[]{String.valueOf(row[0]), String.valueOf(row[1]), String.valueOf(row[2])});
                    }
                }
                case "Order report" -> {
                    ReportService.OrderSummary o = reportService.orders(start, end);
                    lastLines.add("Total: " + o.total());
                    lastLines.add("Completed: " + o.completed());
                    lastLines.add("Cancelled: " + o.cancelled());
                    lastLines.add("Pending/open: " + o.pending());
                    lastCsv.add(new String[]{"Metric", "Value"});
                    lastCsv.add(new String[]{"Total", String.valueOf(o.total())});
                    lastCsv.add(new String[]{"Completed", String.valueOf(o.completed())});
                    lastCsv.add(new String[]{"Cancelled", String.valueOf(o.cancelled())});
                    lastCsv.add(new String[]{"Pending", String.valueOf(o.pending())});
                }
                case "Product report" -> {
                    lastLines.add("Best sellers");
                    lastCsv.add(new String[]{"Item", "Qty", "Revenue"});
                    for (Object[] row : reportService.products(start, end, false)) {
                        lastLines.add(row[0] + "  qty " + row[1] + "  " + Money.format((BigDecimal) row[2], symbol));
                        lastCsv.add(new String[]{String.valueOf(row[0]), String.valueOf(row[1]), String.valueOf(row[2])});
                    }
                    lastLines.add("");
                    lastLines.add("Least sellers");
                    for (Object[] row : reportService.products(start, end, true)) {
                        lastLines.add(row[0] + "  qty " + row[1] + "  " + Money.format((BigDecimal) row[2], symbol));
                    }
                }
                case "Payment report" -> {
                    lastCsv.add(new String[]{"Method", "Amount", "Count"});
                    for (Object[] row : reportService.payments(start, end)) {
                        lastLines.add(row[0] + "  " + Money.format((BigDecimal) row[1], symbol) + "  tx " + row[2]);
                        lastCsv.add(new String[]{String.valueOf(row[0]), String.valueOf(row[1]), String.valueOf(row[2])});
                    }
                }
                case "Inventory report" -> {
                    lastLines.add("Current stock");
                    lastCsv.add(new String[]{"Item", "Qty", "Min", "Alert"});
                    for (InventoryItem item : reportService.inventory(false)) {
                        lastLines.add(item.getIngredientName() + "  " + item.getCurrentQuantity() + " "
                                + item.getUnitName() + (item.isLowStock() ? "  LOW" : ""));
                        lastCsv.add(new String[]{item.getIngredientName(), String.valueOf(item.getCurrentQuantity()),
                                String.valueOf(item.getMinimumStock()), item.isLowStock() ? "LOW" : ""});
                    }
                    lastLines.add("");
                    lastLines.add("Stock movement");
                    for (InventoryTransaction tx : reportService.stockMovement()) {
                        lastLines.add(tx.getCreatedAt() + "  " + tx.getTransactionType() + "  "
                                + tx.getIngredientName() + "  " + tx.getQuantity() + "  " + tx.getReferenceNote());
                    }
                }
                default -> {
                }
            }
            output.setText(String.join("\n", lastLines));
            output.setCaretPosition(0);
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        run();
    }
}

package com.restaurant.reports;

import com.restaurant.config.AppPaths;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.utils.AppException;
import com.restaurant.utils.AppLogger;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ReceiptPrinter {
    private ReceiptPrinter() {
    }

    public static Path save(RestaurantOrder order) {
        try {
            String text = ReceiptFormatter.format(order);
            Path file = AppPaths.getReceiptsDir().resolve(order.getOrderNumber() + ".txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
            return file;
        } catch (Exception e) {
            AppLogger.error("Could not save receipt", e);
            throw new AppException("The receipt could not be saved.");
        }
    }

    public static void print(RestaurantOrder order) {
        String text = ReceiptFormatter.format(order);
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Receipt " + order.getOrderNumber());
        job.setPrintable(new TextPrintable(text));
        boolean ok;
        try {
            ok = job.printDialog();
        } catch (Exception e) {
            AppLogger.error("Print dialog failed", e);
            throw new AppException("The printer dialog could not be opened.");
        }
        if (!ok) {
            return;
        }
        try {
            job.print();
        } catch (PrinterException e) {
            AppLogger.error("Print failed", e);
            throw new AppException("The receipt could not be printed. Check the printer and try again.");
        }
    }

    private record TextPrintable(String text) implements Printable {
        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }
            Graphics2D g = (Graphics2D) graphics;
            g.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g.setFont(new Font("Monospaced", Font.PLAIN, 9));
            int y = 12;
            for (String line : text.split("\n")) {
                g.drawString(line, 0, y);
                y += 12;
            }
            return PAGE_EXISTS;
        }
    }
}

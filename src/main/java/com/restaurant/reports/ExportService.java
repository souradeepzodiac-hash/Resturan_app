package com.restaurant.reports;

import com.restaurant.config.AppPaths;
import com.restaurant.utils.AppException;
import com.restaurant.utils.AppLogger;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterJob;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ExportService {
    private ExportService() {
    }

    public static Path exportCsv(String name, List<String[]> rows) {
        try {
            Path file = AppPaths.getExportsDir().resolve(safe(name) + ".csv");
            StringBuilder sb = new StringBuilder();
            for (String[] row : rows) {
                for (int i = 0; i < row.length; i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append('"').append(row[i] == null ? "" : row[i].replace("\"", "\"\"")).append('"');
                }
                sb.append('\n');
            }
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
            return file;
        } catch (Exception e) {
            AppLogger.error("CSV export failed", e);
            throw new AppException("The CSV file could not be saved.");
        }
    }

    public static Path exportPdf(String title, List<String> lines) {
        Path file = AppPaths.getExportsDir().resolve(safe(title) + ".pdf");
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.LETTER);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = 750;
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA_BOLD, 14);
            cs.newLineAtOffset(50, y);
            cs.showText(title);
            cs.endText();
            y -= 24;
            cs.setFont(PDType1Font.HELVETICA, 10);
            for (String line : lines) {
                if (y < 50) {
                    cs.close();
                    page = new PDPage(PDRectangle.LETTER);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    cs.setFont(PDType1Font.HELVETICA, 10);
                    y = 750;
                }
                cs.beginText();
                cs.newLineAtOffset(50, y);
                cs.showText(sanitize(line));
                cs.endText();
                y -= 14;
            }
            cs.close();
            doc.save(file.toFile());
            return file;
        } catch (Exception e) {
            AppLogger.error("PDF export failed", e);
            throw new AppException("The PDF file could not be created.");
        }
    }

    public static void printLines(String jobName, List<String> lines) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(jobName);
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g = (Graphics2D) graphics;
            g.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g.setFont(new Font("SansSerif", Font.PLAIN, 10));
            int y = 12;
            for (String line : lines) {
                g.drawString(line, 0, y);
                y += 14;
            }
            return Printable.PAGE_EXISTS;
        });
        try {
            if (job.printDialog()) {
                job.print();
            }
        } catch (Exception e) {
            AppLogger.error("Report print failed", e);
            throw new AppException("The report could not be printed.");
        }
    }

    private static String safe(String name) {
        return name.replaceAll("[^A-Za-z0-9._-]+", "_");
    }

    private static String sanitize(String line) {
        if (line == null) {
            return "";
        }
        return line.replace('\t', ' ').replaceAll("[\\r\\n]", " ");
    }
}

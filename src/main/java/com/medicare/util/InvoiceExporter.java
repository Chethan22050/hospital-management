package com.medicare.util;

import com.medicare.config.AppConfig;
import com.medicare.exception.MedicareException;
import com.medicare.model.Bill;
import com.medicare.model.Payment;
import com.medicare.model.interfaces.Exportable;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Generates formatted downloadable invoices (TXT/HTML) using File I/O
 * and prints invoices via Java's PrinterJob API.
 * Demonstrates Interfaces (Exportable), Method Overloading, and File Handling.
 */
public class InvoiceExporter implements Exportable {

    private final Bill bill;
    private final List<Payment> payments;

    public InvoiceExporter(Bill bill, List<Payment> payments) {
        this.bill = bill;
        this.payments = payments != null ? payments : List.of();
    }

    /**
     * Method Overloading: exports into the default configured invoices directory.
     */
    public File exportToDefaultDirectory() throws MedicareException {
        Path dir = Paths.get(AppConfig.getInvoiceExportDir());
        try {
            Files.createDirectories(dir);
        } catch (IOException ex) {
            throw new MedicareException("Could not create invoice directory: " + ex.getMessage(), ex);
        }
        File file = dir.resolve(bill.getInvoiceNumber() + ".txt").toFile();
        return exportToFile(file);
    }

    /**
     * Exports formatted invoice content (TXT or HTML depending on extension) to destination file.
     */
    @Override
    public File exportToFile(File destination) throws MedicareException {
        if (destination == null) {
            throw new MedicareException("Destination file cannot be null.");
        }
        File parent = destination.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new MedicareException("Unable to create target directory: " + parent.getAbsolutePath());
        }
        String content = destination.getName().toLowerCase().endsWith(".html")
                ? formatHtmlContent()
                : formatExportContent();
        try (BufferedWriter writer = Files.newBufferedWriter(destination.toPath(), StandardCharsets.UTF_8)) {
            writer.write(content);
            return destination;
        } catch (IOException ex) {
            throw new MedicareException("Failed to export invoice: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String formatExportContent() {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================\n");
        sb.append("              ").append(AppConfig.getHospitalName()).append("\n");
        sb.append("         ").append(AppConfig.getHospitalAddress()).append("\n");
        sb.append("                 Phone: ").append(AppConfig.getHospitalPhone()).append("\n");
        sb.append("====================================================================\n");
        sb.append("                        TAX INVOICE / RECEIPT\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("Invoice No     : %-20s Status : %s%n",
                bill.getInvoiceNumber(), bill.getBillStatus().getDisplayName()));
        sb.append(String.format("Booking Code   : %-20s Date   : %s%n",
                safe(bill.getBookingCode()), DateTimeUtil.formatDateTime(bill.getGeneratedAt())));
        sb.append(String.format("Patient Name   : %-20s Phone  : %s%n",
                safe(bill.getPatientName()), safe(bill.getPatientPhone())));
        sb.append(String.format("Consulting Dr. : %-20s Visit  : %s%n",
                safe(bill.getDoctorName()), DateTimeUtil.formatDate(bill.getAppointmentDate())));
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("%-44s %20s%n", "Description", "Amount (INR)"));
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("%-44s %20s%n", "Doctor Consultation Fee",
                DateTimeUtil.formatCurrency(bill.getConsultationFee())));
        sb.append(String.format("%-44s %20s%n", "Diagnostics / Procedure Charges",
                DateTimeUtil.formatCurrency(bill.getExtraCharges())));
        sb.append(String.format("%-44s %20s%n", "Discount Applied",
                "-" + DateTimeUtil.formatCurrency(bill.getDiscountAmount())));
        sb.append(String.format("%-44s %20s%n", "Subtotal",
                DateTimeUtil.formatCurrency(bill.calculateSubtotal())));
        sb.append(String.format("%-44s %20s%n", "GST / Healthcare Service Tax (5%)",
                DateTimeUtil.formatCurrency(bill.getTaxAmount())));
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("%-44s %20s%n", "NET PAYABLE TOTAL",
                DateTimeUtil.formatCurrency(bill.getTotalAmount())));
        sb.append(String.format("%-44s %20s%n", "Total Paid",
                DateTimeUtil.formatCurrency(bill.getPaidAmount())));
        sb.append(String.format("%-44s %20s%n", "Balance Due",
                DateTimeUtil.formatCurrency(bill.getBalanceDue())));
        sb.append("--------------------------------------------------------------------\n");
        if (!payments.isEmpty()) {
            sb.append("PAYMENT TRANSACTIONS:\n");
            for (Payment p : payments) {
                sb.append(String.format("  - %s | %s | %-12s | %s%n",
                        DateTimeUtil.formatDateTime(p.getPaymentDate()),
                        p.getTransactionRef(),
                        p.getPaymentMethod().getDisplayName(),
                        DateTimeUtil.formatCurrency(p.getAmountPaid())));
            }
            sb.append("--------------------------------------------------------------------\n");
        }
        if (bill.getNotes() != null && !bill.getNotes().isBlank()) {
            sb.append("Notes: ").append(bill.getNotes()).append("\n");
        }
        sb.append("Note: Academic Demonstration Invoice (MEDICARE HMS - VTU Project)\n");
        sb.append("====================================================================\n");
        return sb.toString();
    }

    public String formatHtmlContent() {
        StringBuilder rows = new StringBuilder();
        for (Payment p : payments) {
            rows.append("<tr><td>").append(DateTimeUtil.formatDateTime(p.getPaymentDate())).append("</td>")
                .append("<td>").append(escapeHtml(p.getTransactionRef())).append("</td>")
                .append("<td>").append(escapeHtml(p.getPaymentMethod().getDisplayName())).append("</td>")
                .append("<td style='text-align:right;'>").append(DateTimeUtil.formatCurrency(p.getAmountPaid())).append("</td></tr>");
        }
        return """
               <!DOCTYPE html>
               <html lang="en">
               <head><meta charset="UTF-8"><title>Invoice %s</title>
               <style>
                 body{font-family:'Segoe UI',Arial,sans-serif;background:#f4f8fc;color:#0f172a;padding:32px;}
                 .card{max-width:740px;margin:auto;background:#fff;border:1px solid #e2e8f0;border-radius:12px;padding:28px;}
                 .hdr{display:flex;justify-content:space-between;border-bottom:2px solid #1565c0;padding-bottom:14px;margin-bottom:18px;}
                 .brand{color:#1565c0;font-size:22px;font-weight:700;}
                 .badge{background:#ccfbf1;color:#0f766e;padding:4px 12px;border-radius:99px;font-weight:600;font-size:12px;}
                 table{width:100%%;border-collapse:collapse;margin-top:14px;}
                 th,td{padding:10px;border-bottom:1px solid #e2e8f0;text-align:left;font-size:14px;}
                 th{background:#f8fafc;color:#475569;}
                 .tot{font-weight:700;font-size:16px;color:#1565c0;}
               </style></head>
               <body><div class="card">
                 <div class="hdr">
                   <div><div class="brand">MEDICARE</div><div>%s</div><div style="font-size:12px;color:#64748b;">%s | %s</div></div>
                   <div style="text-align:right;"><div style="font-size:18px;font-weight:700;">%s</div><span class="badge">%s</span></div>
                 </div>
                 <p><b>Patient:</b> %s (%s) &nbsp;|&nbsp; <b>Doctor:</b> %s &nbsp;|&nbsp; <b>Booking:</b> %s</p>
                 <table>
                   <tr><th>Charge Item</th><th style="text-align:right;">Amount</th></tr>
                   <tr><td>Doctor Consultation Fee</td><td style="text-align:right;">%s</td></tr>
                   <tr><td>Additional / Lab Charges</td><td style="text-align:right;">%s</td></tr>
                   <tr><td>Discount</td><td style="text-align:right;">-%s</td></tr>
                   <tr><td>Tax (5%%)</td><td style="text-align:right;">%s</td></tr>
                   <tr class="tot"><td>Net Payable Total</td><td style="text-align:right;">%s</td></tr>
                   <tr><td>Total Paid</td><td style="text-align:right;">%s</td></tr>
                   <tr><td><b>Balance Due</b></td><td style="text-align:right;"><b>%s</b></td></tr>
                 </table>
                 %s
                 <p style="margin-top:24px;font-size:12px;color:#64748b;">Academic Demonstration Invoice - MEDICARE Smart Healthcare Management System</p>
               </div></body></html>
               """.formatted(
                escapeHtml(bill.getInvoiceNumber()),
                escapeHtml(AppConfig.getHospitalName()),
                escapeHtml(AppConfig.getHospitalAddress()),
                escapeHtml(AppConfig.getHospitalPhone()),
                escapeHtml(bill.getInvoiceNumber()),
                escapeHtml(bill.getBillStatus().getDisplayName()),
                escapeHtml(safe(bill.getPatientName())),
                escapeHtml(safe(bill.getPatientPhone())),
                escapeHtml(safe(bill.getDoctorName())),
                escapeHtml(safe(bill.getBookingCode())),
                DateTimeUtil.formatCurrency(bill.getConsultationFee()),
                DateTimeUtil.formatCurrency(bill.getExtraCharges()),
                DateTimeUtil.formatCurrency(bill.getDiscountAmount()),
                DateTimeUtil.formatCurrency(bill.getTaxAmount()),
                DateTimeUtil.formatCurrency(bill.getTotalAmount()),
                DateTimeUtil.formatCurrency(bill.getPaidAmount()),
                DateTimeUtil.formatCurrency(bill.getBalanceDue()),
                payments.isEmpty() ? "" : "<h4>Payments</h4><table><tr><th>Date</th><th>Ref</th><th>Method</th><th style='text-align:right;'>Paid</th></tr>" + rows + "</table>"
        );
    }

    public boolean printWithDialog() throws MedicareException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("MEDICARE Invoice - " + bill.getInvoiceNumber());
        String[] lines = formatExportContent().split("\\R");
        job.setPrintable(new Printable() {
            @Override
            public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
                if (pageIndex > 0) {
                    return NO_SUCH_PAGE;
                }
                Graphics2D g2 = (Graphics2D) graphics;
                g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
                g2.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
                int y = 20;
                for (String line : lines) {
                    g2.drawString(line, 12, y);
                    y += 14;
                }
                return PAGE_EXISTS;
            }
        });
        if (job.printDialog()) {
            try {
                job.print();
                return true;
            } catch (PrinterException ex) {
                throw new MedicareException("Printing failed: " + ex.getMessage(), ex);
            }
        }
        return false;
    }

    private static String safe(String val) {
        return val != null ? val : "-";
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

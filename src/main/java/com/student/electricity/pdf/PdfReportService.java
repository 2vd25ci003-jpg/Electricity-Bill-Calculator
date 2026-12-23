package com.student.electricity.pdf;

import com.student.electricity.config.AppConfig;
import com.student.electricity.models.Bill;
import com.student.electricity.models.BillSlabItem;
import com.student.electricity.models.Customer;
import com.student.electricity.models.Payment;
import com.student.electricity.utils.DateUtils;
import com.student.electricity.utils.FormatUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.printing.PDFPageable;

import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates professional Electricity Bill PDFs and Payment Receipt PDFs using Apache PDFBox.
 */
public class PdfReportService {

    private static final PDType1Font FONT_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font FONT_REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font FONT_MONO = new PDType1Font(Standard14Fonts.FontName.COURIER);

    public Path generateBillPdf(Bill bill, Customer customer, String utilityName, Path outputPath) throws IOException {
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float pageWidth = page.getMediaBox().getWidth();
                float margin = 48;
                float y = 780;

                // Header Banner (Graphite)
                cs.setNonStrokingColor(new Color(32, 35, 41));
                cs.addRect(0, 725, pageWidth, 117);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, FONT_BOLD, 18, margin, y, safe(utilityName));
                drawText(cs, FONT_REGULAR, 10, margin, y - 18,
                        "ELECTRICITY BILLING MANAGEMENT SYSTEM V" + AppConfig.APP_VERSION + " | TAX INVOICE / ENERGY BILL");
                drawText(cs, FONT_BOLD, 14, pageWidth - margin - 170, y - 6, "BILL #: " + safe(bill.getBillNumber()));
                drawText(cs, FONT_REGULAR, 10, pageWidth - margin - 170, y - 22, "STATUS: " + bill.getStatus().getDisplayName().toUpperCase());

                y = 695;
                cs.setNonStrokingColor(new Color(23, 25, 30));

                // Customer & Bill Metadata Two-Column Box
                drawSectionTitle(cs, margin, y, "CONSUMER & BILLING DETAILS");
                y -= 18;
                drawKeyValue(cs, margin, y, "Consumer ID:", safe(bill.getConsumerId()));
                drawKeyValue(cs, margin + 270, y, "Billing Month:", safe(bill.getBillingMonth()));
                y -= 16;
                drawKeyValue(cs, margin, y, "Customer Name:", safe(bill.getCustomerName()));
                drawKeyValue(cs, margin + 270, y, "Bill Date:", DateUtils.formatDisplay(bill.getBillDate()));
                y -= 16;
                drawKeyValue(cs, margin, y, "Connection Type:", bill.getConnectionType().getDisplayName());
                drawKeyValue(cs, margin + 270, y, "Due Date:", DateUtils.formatDisplay(bill.getDueDate()));
                y -= 16;
                if (customer != null) {
                    drawKeyValue(cs, margin, y, "Mobile / Email:", safe(customer.getMobile()) + " | " + safe(customer.getEmail()));
                    drawKeyValue(cs, margin + 270, y, "City / PIN:", safe(customer.getCity()) + " - " + safe(customer.getPinCode()));
                    y -= 16;
                    drawKeyValue(cs, margin, y, "Address:", safe(customer.getAddress()) + ", " + safe(customer.getState()));
                    y -= 18;
                }

                // Meter Reading Summary
                y -= 8;
                drawDivider(cs, margin, y, pageWidth - margin);
                y -= 20;
                drawSectionTitle(cs, margin, y, "METER READING SUMMARY");
                y -= 18;
                drawKeyValue(cs, margin, y, "Previous Reading:", bill.getPreviousReading() + " kWh");
                drawKeyValue(cs, margin + 180, y, "Current Reading:", bill.getCurrentReading() + " kWh");
                drawKeyValue(cs, margin + 360, y, "Units Consumed:", bill.getUnitsConsumed() + " kWh");
                y -= 22;

                // Slab Breakdown Table
                drawDivider(cs, margin, y, pageWidth - margin);
                y -= 20;
                drawSectionTitle(cs, margin, y, "SLAB-WISE ENERGY CHARGES");
                y -= 18;

                // Table header
                cs.setNonStrokingColor(new Color(245, 241, 232));
                cs.addRect(margin, y - 5, pageWidth - 2 * margin, 20);
                cs.fill();
                cs.setNonStrokingColor(new Color(23, 25, 30));
                drawText(cs, FONT_BOLD, 10, margin + 8, y, "Slab Description");
                drawText(cs, FONT_BOLD, 10, margin + 220, y, "Units");
                drawText(cs, FONT_BOLD, 10, margin + 300, y, "Rate/Unit");
                drawText(cs, FONT_BOLD, 10, margin + 400, y, "Amount");
                y -= 20;

                for (BillSlabItem item : bill.getSlabItems()) {
                    drawText(cs, FONT_REGULAR, 10, margin + 8, y, safe(item.description()));
                    drawText(cs, FONT_MONO, 10, margin + 220, y, String.valueOf(item.units()));
                    drawText(cs, FONT_MONO, 10, margin + 300, y, FormatUtils.formatCurrencyAscii(item.rate()));
                    drawText(cs, FONT_MONO, 10, margin + 400, y, FormatUtils.formatCurrencyAscii(item.amount()));
                    y -= 16;
                }

                // Totals Box
                y -= 10;
                drawDivider(cs, margin, y, pageWidth - margin);
                y -= 22;
                drawSectionTitle(cs, margin, y, "BILL SUMMARY");
                y -= 18;

                drawSummaryRow(cs, margin, pageWidth - margin, y, "Energy Charge", FormatUtils.formatCurrencyAscii(bill.getEnergyCharge()), false);
                y -= 16;
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Fixed Charge", FormatUtils.formatCurrencyAscii(bill.getFixedCharge()), false);
                y -= 16;
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Electricity Duty", FormatUtils.formatCurrencyAscii(bill.getElectricityDuty()), false);
                y -= 16;
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Additional Charges", FormatUtils.formatCurrencyAscii(bill.getAdditionalCharges()), false);
                y -= 16;
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Subsidy / Discount (-)", "- " + FormatUtils.formatCurrencyAscii(bill.getSubsidyDiscount()), false);
                y -= 16;
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Previous Outstanding Balance", FormatUtils.formatCurrencyAscii(bill.getPreviousOutstanding()), false);
                y -= 20;

                cs.setNonStrokingColor(new Color(32, 35, 41));
                cs.addRect(margin, y - 6, pageWidth - 2 * margin, 24);
                cs.fill();
                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, FONT_BOLD, 12, margin + 10, y + 2, "TOTAL PAYABLE AMOUNT");
                drawText(cs, FONT_BOLD, 12, pageWidth - margin - 130, y + 2, FormatUtils.formatCurrencyAscii(bill.getTotalPayable()));
                y -= 28;

                cs.setNonStrokingColor(new Color(23, 25, 30));
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Amount Paid", FormatUtils.formatCurrencyAscii(bill.getPaidAmount()), false);
                y -= 16;
                drawSummaryRow(cs, margin, pageWidth - margin, y, "Remaining Balance", FormatUtils.formatCurrencyAscii(bill.getRemainingBalance()), true);

                // Footer
                drawDivider(cs, margin, 78, pageWidth - margin);
                cs.setNonStrokingColor(new Color(113, 113, 122));
                drawText(cs, FONT_REGULAR, 9, margin, 60, AppConfig.ACADEMIC_NOTE);
                drawText(cs, FONT_REGULAR, 9, margin, 46, "Generated by Electricity Billing Management System V" + AppConfig.APP_VERSION);
            }

            doc.save(outputPath.toFile());
        }
        return outputPath;
    }

    public Path generateReceiptPdf(Payment payment, Bill bill, String utilityName, Path outputPath) throws IOException {
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float pageWidth = page.getMediaBox().getWidth();
                float margin = 48;
                float y = 780;

                cs.setNonStrokingColor(new Color(32, 35, 41));
                cs.addRect(0, 725, pageWidth, 117);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, FONT_BOLD, 18, margin, y, safe(utilityName));
                drawText(cs, FONT_REGULAR, 10, margin, y - 18, "OFFICIAL PAYMENT RECEIPT (OFFLINE ACADEMIC RECORD)");
                drawText(cs, FONT_BOLD, 13, pageWidth - margin - 185, y - 6, "RECEIPT #: " + safe(payment.getReceiptNumber()));
                drawText(cs, FONT_REGULAR, 10, pageWidth - margin - 185, y - 22, "DATE: " + DateUtils.formatDisplay(payment.getPaymentDate()));

                y = 690;
                cs.setNonStrokingColor(new Color(23, 25, 30));
                drawSectionTitle(cs, margin, y, "PAYMENT & CONSUMER INFORMATION");
                y -= 22;

                drawKeyValue(cs, margin, y, "Customer Name:", safe(payment.getCustomerName()));
                y -= 18;
                drawKeyValue(cs, margin, y, "Consumer ID:", safe(payment.getConsumerId()));
                y -= 18;
                drawKeyValue(cs, margin, y, "Bill Number:", safe(payment.getBillNumber()));
                y -= 18;
                drawKeyValue(cs, margin, y, "Payment Method:", payment.getPaymentMethod().getDisplayName());
                y -= 18;
                drawKeyValue(cs, margin, y, "Transaction Ref:", safe(payment.getTransactionRef()));
                y -= 18;
                drawKeyValue(cs, margin, y, "Notes:", safe(payment.getNotes()));
                y -= 28;

                drawDivider(cs, margin, y, pageWidth - margin);
                y -= 24;

                if (bill != null) {
                    drawSummaryRow(cs, margin, pageWidth - margin, y, "Total Bill Amount", FormatUtils.formatCurrencyAscii(bill.getTotalPayable()), false);
                    y -= 18;
                    drawSummaryRow(cs, margin, pageWidth - margin, y, "Total Paid To Date", FormatUtils.formatCurrencyAscii(bill.getPaidAmount()), false);
                    y -= 18;
                    drawSummaryRow(cs, margin, pageWidth - margin, y, "Remaining Bill Balance", FormatUtils.formatCurrencyAscii(bill.getRemainingBalance()), false);
                    y -= 24;
                }

                cs.setNonStrokingColor(new Color(16, 185, 129));
                cs.addRect(margin, y - 6, pageWidth - 2 * margin, 26);
                cs.fill();
                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, FONT_BOLD, 12, margin + 10, y + 3, "AMOUNT PAID THIS RECEIPT");
                drawText(cs, FONT_BOLD, 12, pageWidth - margin - 130, y + 3, FormatUtils.formatCurrencyAscii(payment.getAmountPaid()));

                drawDivider(cs, margin, 78, pageWidth - margin);
                cs.setNonStrokingColor(new Color(113, 113, 122));
                drawText(cs, FONT_REGULAR, 9, margin, 60, AppConfig.ACADEMIC_NOTE);
                drawText(cs, FONT_REGULAR, 9, margin, 46, "This receipt is generated locally for academic demonstration.");
            }

            doc.save(outputPath.toFile());
        }
        return outputPath;
    }

    public void printPdf(Path pdfPath) throws IOException, PrinterException {
        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setPageable(new PDFPageable(document));
            if (job.printDialog()) {
                job.print();
            }
        }
    }

    public void openPdf(Path pdfPath) throws IOException {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(pdfPath.toFile());
        }
    }

    private static void drawSectionTitle(PDPageContentStream cs, float x, float y, String title) throws IOException {
        cs.setNonStrokingColor(new Color(217, 164, 65));
        drawText(cs, FONT_BOLD, 11, x, y, title);
        cs.setNonStrokingColor(new Color(23, 25, 30));
    }

    private static void drawKeyValue(PDPageContentStream cs, float x, float y, String key, String value) throws IOException {
        drawText(cs, FONT_BOLD, 10, x, y, key);
        drawText(cs, FONT_REGULAR, 10, x + 98, y, value);
    }

    private static void drawSummaryRow(PDPageContentStream cs, float left, float right, float y, String label, String value, boolean bold) throws IOException {
        PDType1Font font = bold ? FONT_BOLD : FONT_REGULAR;
        drawText(cs, font, 10, left + 8, y, label);
        drawText(cs, FONT_MONO, 10, right - 120, y, value);
    }

    private static void drawDivider(PDPageContentStream cs, float x1, float y, float x2) throws IOException {
        cs.setStrokingColor(new Color(212, 212, 216));
        cs.setLineWidth(0.8f);
        cs.moveTo(x1, y);
        cs.lineTo(x2, y);
        cs.stroke();
    }

    private static void drawText(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(sanitizeAscii(text));
        cs.endText();
    }

    private static String safe(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private static String sanitizeAscii(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c == '₹') {
                sb.append("Rs.");
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}

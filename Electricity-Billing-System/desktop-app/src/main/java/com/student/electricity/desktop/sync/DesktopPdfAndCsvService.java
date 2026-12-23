package com.student.electricity.desktop.sync;

import com.student.electricity.shared.models.Bill;
import com.student.electricity.shared.models.Customer;
import com.student.electricity.shared.utilities.DateUtils;
import com.student.electricity.shared.utilities.FormatUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Generates Graphite Luxe PDF bills (Apache PDFBox) and CSV exports for the JavaFX desktop app.
 */
public class DesktopPdfAndCsvService {
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font REG = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    public Path exportBillPdf(Bill bill, Path output) throws IOException {
        if (output.getParent() != null) Files.createDirectories(output.getParent());
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.setNonStrokingColor(new Color(32, 35, 41));
                cs.addRect(0, 740, page.getMediaBox().getWidth(), 102);
                cs.fill();
                cs.setNonStrokingColor(Color.WHITE);
                draw(cs, BOLD, 16, 48, 790, "ELECTRICITY BILLING MANAGEMENT SYSTEM V3.0");
                draw(cs, REG, 11, 48, 770, "Bill #: " + bill.getBillNumber() + "  |  Status: " + bill.getStatus());

                cs.setNonStrokingColor(new Color(23, 25, 30));
                int y = 700;
                draw(cs, BOLD, 12, 48, y, "Customer: " + bill.getCustomerName() + " (" + bill.getConsumerId() + ")");
                y -= 20;
                draw(cs, REG, 11, 48, y, "Billing Month: " + bill.getBillingMonth() + "  |  Units: " + bill.getUnitsConsumed() + " kWh");
                y -= 20;
                draw(cs, REG, 11, 48, y, "Energy Charge: " + FormatUtils.formatCurrencyAscii(bill.getEnergyCharge()));
                y -= 18;
                draw(cs, REG, 11, 48, y, "Fixed Charge: " + FormatUtils.formatCurrencyAscii(bill.getFixedCharge()));
                y -= 18;
                draw(cs, REG, 11, 48, y, "Electricity Duty: " + FormatUtils.formatCurrencyAscii(bill.getElectricityDuty()));
                y -= 24;
                cs.setNonStrokingColor(new Color(16, 185, 129));
                draw(cs, BOLD, 13, 48, y, "TOTAL PAYABLE: " + FormatUtils.formatCurrencyAscii(bill.getTotalPayable()));
            }
            doc.save(output.toFile());
        }
        return output;
    }

    public Path exportBillsCsv(List<Bill> bills, Path output) throws IOException {
        if (output.getParent() != null) Files.createDirectories(output.getParent());
        StringBuilder sb = new StringBuilder("BillNumber,ConsumerID,CustomerName,Month,Units,TotalPayable,PaidAmount,Status,DueDate\n");
        for (Bill b : bills) {
            sb.append(csv(b.getBillNumber())).append(',')
              .append(csv(b.getConsumerId())).append(',')
              .append(csv(b.getCustomerName())).append(',')
              .append(csv(b.getBillingMonth())).append(',')
              .append(b.getUnitsConsumed()).append(',')
              .append(b.getTotalPayable()).append(',')
              .append(b.getPaidAmount()).append(',')
              .append(b.getStatus().name()).append(',')
              .append(DateUtils.formatIso(b.getDueDate())).append('\n');
        }
        Files.writeString(output, sb.toString());
        return output;
    }

    public Path exportCustomersCsv(List<Customer> customers, Path output) throws IOException {
        if (output.getParent() != null) Files.createDirectories(output.getParent());
        StringBuilder sb = new StringBuilder("ConsumerID,FullName,Mobile,City,State,Type\n");
        for (Customer c : customers) {
            sb.append(csv(c.getConsumerId())).append(',')
              .append(csv(c.getFullName())).append(',')
              .append(csv(c.getMobile())).append(',')
              .append(csv(c.getCity())).append(',')
              .append(csv(c.getState())).append(',')
              .append(c.getConnectionType().name()).append('\n');
        }
        Files.writeString(output, sb.toString());
        return output;
    }

    private void draw(PDPageContentStream cs, PDType1Font f, float size, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(f, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text.replace("₹", "Rs."));
        cs.endText();
    }

    private String csv(String v) {
        if (v == null) return "";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}

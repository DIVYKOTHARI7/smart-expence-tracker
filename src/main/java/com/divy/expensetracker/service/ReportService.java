package com.divy.expensetracker.service;

import com.divy.expensetracker.model.Transaction;
import com.divy.expensetracker.model.User;
import com.divy.expensetracker.repository.TransactionRepository;
import com.divy.expensetracker.repository.UserRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public ReportService(TransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    private List<Transaction> getTransactions(String email, Integer month, Integer year) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (year != null && month != null) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            return transactionRepository.findByUserIdAndDateBetweenOrderByDateDesc(user.getId(), start, end);
        } else if (year != null) {
            LocalDate start = LocalDate.of(year, 1, 1);
            LocalDate end = LocalDate.of(year, 12, 31);
            return transactionRepository.findByUserIdAndDateBetweenOrderByDateDesc(user.getId(), start, end);
        }
        return transactionRepository.findByUserIdOrderByDateDesc(user.getId());
    }

    // Feature 34: PDF Report Export
    public byte[] generatePdfReport(String email, Integer month, Integer year) throws Exception {
        List<Transaction> list = getTransactions(email, month, year);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        doc.add(new Paragraph("Smart Expense Tracker - Financial Report", titleFont));
        doc.add(new Paragraph("User: " + email));
        doc.add(new Paragraph("Period: " + (year != null ? (month != null ? month + "/" + year : year) : "All Time")));
        doc.add(new Paragraph(" "));

        double totalIncome = list.stream().filter(t -> "INCOME".equalsIgnoreCase(t.getType())).mapToDouble(Transaction::getAmount).sum();
        double totalExpense = list.stream().filter(t -> "EXPENSE".equalsIgnoreCase(t.getType())).mapToDouble(Transaction::getAmount).sum();
        doc.add(new Paragraph(String.format("Total Income: Rs. %.2f   |   Total Expense: Rs. %.2f   |   Net: Rs. %.2f",
                totalIncome, totalExpense, totalIncome - totalExpense)));
        doc.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.addCell("Date");
        table.addCell("Title");
        table.addCell("Category");
        table.addCell("Mode");
        table.addCell("Amount (Rs.)");

        for (Transaction tx : list) {
            table.addCell(tx.getDate().toString());
            table.addCell(tx.getTitle());
            table.addCell(tx.getCategory());
            table.addCell(tx.getPaymentMode());
            table.addCell((tx.getType().equalsIgnoreCase("EXPENSE") ? "-" : "+") + tx.getAmount());
        }

        doc.add(table);
        doc.close();
        return out.toByteArray();
    }

    // Feature 35: CSV Report Export
    public byte[] generateCsvReport(String email, Integer month, Integer year) throws Exception {
        List<Transaction> list = getTransactions(email, month, year);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer,
                     CSVFormat.DEFAULT.builder()
                             .setHeader("Date", "Title", "Category", "Type", "Payment Mode", "Amount")
                             .build())) {
            for (Transaction tx : list) {
                printer.printRecord(
                        tx.getDate(),
                        tx.getTitle(),
                        tx.getCategory(),
                        tx.getType(),
                        tx.getPaymentMode(),
                        tx.getAmount()
                );
            }
            printer.flush();
        }
        return out.toByteArray();
    }
}
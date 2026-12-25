package com.divy.expensetracker.service;

import com.divy.expensetracker.model.Transaction;
import com.divy.expensetracker.model.User;
import com.divy.expensetracker.repository.TransactionRepository;
import com.divy.expensetracker.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Value("${file.upload-dir:uploads/}")
    private String uploadDir;

    public TransactionService(TransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<Transaction> getFilteredTransactions(
            String email, String search, String category, String type,
            LocalDate startDate, LocalDate endDate
    ) {
        User user = getUserByEmail(email);
        List<Transaction> list = transactionRepository.findByUserIdOrderByDateDesc(user.getId());

        return list.stream()
                .filter(t -> search == null || search.isBlank() ||
                        t.getTitle().toLowerCase().contains(search.toLowerCase()))
                .filter(t -> category == null || category.isBlank() ||
                        t.getCategory().equalsIgnoreCase(category))
                .filter(t -> type == null || type.isBlank() ||
                        t.getType().equalsIgnoreCase(type))
                .filter(t -> startDate == null || !t.getDate().isBefore(startDate))
                .filter(t -> endDate == null || !t.getDate().isAfter(endDate))
                .toList();
    }

    public Transaction addTransaction(String email, Transaction tx) {
        User user = getUserByEmail(email);
        tx.setUser(user);
        if (tx.getDate() == null) tx.setDate(LocalDate.now());
        if (tx.isRecurring() && tx.getNextDueDate() == null) {
            tx.setNextDueDate(tx.getDate().plusMonths(1));
        }
        return transactionRepository.save(tx);
    }

    public Transaction updateTransaction(String email, Long id, Transaction updated) {
        User user = getUserByEmail(email);
        Transaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        if (!existing.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access");
        }

        existing.setTitle(updated.getTitle());
        existing.setAmount(updated.getAmount());
        existing.setType(updated.getType());
        existing.setCategory(updated.getCategory());
        existing.setPaymentMode(updated.getPaymentMode());
        existing.setDate(updated.getDate());
        existing.setRecurring(updated.isRecurring());
        existing.setNextDueDate(updated.getNextDueDate());
        return transactionRepository.save(existing);
    }

    public void deleteTransaction(String email, Long id) {
        User user = getUserByEmail(email);
        Transaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        if (!existing.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access");
        }
        transactionRepository.delete(existing);
    }

    // Feature 29: Receipt Upload
    public String uploadReceipt(String email, Long id, MultipartFile file) throws IOException {
        User user = getUserByEmail(email);
        Transaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        if (!existing.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access");
        }

        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path filePath = uploadPath.resolve(fileName);
        Files.copy(file.getInputStream(), filePath);

        existing.setReceiptPath(fileName);
        transactionRepository.save(existing);
        return fileName;
    }

    // Feature 25: Automatic Recurring Expenses (runs daily at midnight)
    @Scheduled(cron = "0 0 0 * * ?")
    public void processRecurringTransactions() {
        LocalDate today = LocalDate.now();
        List<Transaction> due = transactionRepository.findByRecurringTrueAndNextDueDateLessThanEqual(today);
        for (Transaction tx : due) {
            Transaction copy = new Transaction();
            copy.setUser(tx.getUser());
            copy.setTitle(tx.getTitle() + " (Recurring)");
            copy.setAmount(tx.getAmount());
            copy.setType(tx.getType());
            copy.setCategory(tx.getCategory());
            copy.setPaymentMode(tx.getPaymentMode());
            copy.setDate(today);
            copy.setRecurring(false);
            transactionRepository.save(copy);

            tx.setNextDueDate(tx.getNextDueDate().plusMonths(1));
            transactionRepository.save(tx);
        }
    }
}
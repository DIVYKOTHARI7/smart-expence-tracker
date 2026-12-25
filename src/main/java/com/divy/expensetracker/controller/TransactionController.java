package com.divy.expensetracker.controller;

import com.divy.expensetracker.model.Transaction;
import com.divy.expensetracker.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getAll(
            Authentication auth,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(
            transactionService.getFilteredTransactions(auth.getName(), search, category, type, startDate, endDate)
        );
    }

    @PostMapping
    public ResponseEntity<Transaction> add(Authentication auth, @Valid @RequestBody Transaction tx) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.addTransaction(auth.getName(), tx));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Transaction> update(
            Authentication auth, @PathVariable Long id, @Valid @RequestBody Transaction tx
    ) {
        return ResponseEntity.ok(transactionService.updateTransaction(auth.getName(), id, tx));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(Authentication auth, @PathVariable Long id) {
        transactionService.deleteTransaction(auth.getName(), id);
        return ResponseEntity.ok(Map.of("message", "Transaction deleted"));
    }

    @PostMapping("/{id}/receipt")
    public ResponseEntity<?> uploadReceipt(
            Authentication auth, @PathVariable Long id, @RequestParam("file") MultipartFile file
    ) throws IOException {
        String fileName = transactionService.uploadReceipt(auth.getName(), id, file);
        return ResponseEntity.ok(Map.of("message", "Receipt uploaded", "fileName", fileName));
    }
}
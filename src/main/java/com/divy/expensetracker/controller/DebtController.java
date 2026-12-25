package com.divy.expensetracker.controller;

import com.divy.expensetracker.model.DebtRecord;
import com.divy.expensetracker.service.DebtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/debts")
@CrossOrigin(origins = "*")
public class DebtController {

    private final DebtService debtService;

    public DebtController(DebtService debtService) {
        this.debtService = debtService;
    }

    @GetMapping
    public ResponseEntity<List<DebtRecord>> getAll(Authentication auth) {
        return ResponseEntity.ok(debtService.getAll(auth.getName()));
    }

    @PostMapping
    public ResponseEntity<DebtRecord> add(Authentication auth, @Valid @RequestBody DebtRecord record) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(debtService.addDebt(auth.getName(), record));
    }

    @PutMapping("/{id}/repay")
    public ResponseEntity<DebtRecord> repay(
            Authentication auth, @PathVariable Long id, @RequestBody Map<String, Double> body
    ) {
        return ResponseEntity.ok(debtService.recordRepayment(auth.getName(), id, body.get("amount")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(Authentication auth, @PathVariable Long id) {
        debtService.deleteDebt(auth.getName(), id);
        return ResponseEntity.ok(Map.of("message", "Debt record deleted"));
    }
}
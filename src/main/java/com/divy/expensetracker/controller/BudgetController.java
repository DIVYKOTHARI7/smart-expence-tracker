package com.divy.expensetracker.controller;

import com.divy.expensetracker.model.Budget;
import com.divy.expensetracker.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/budgets")
@CrossOrigin(origins = "*")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public ResponseEntity<?> getProgress(
            Authentication auth,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year
    ) {
        LocalDate now = LocalDate.now();
        int m = month != null ? month : now.getMonthValue();
        int y = year != null ? year : now.getYear();
        return ResponseEntity.ok(budgetService.getBudgetProgress(auth.getName(), m, y));
    }

    @PostMapping
    public ResponseEntity<Budget> save(Authentication auth, @Valid @RequestBody Budget budget) {
        return ResponseEntity.ok(budgetService.saveOrUpdateBudget(auth.getName(), budget));
    }
}
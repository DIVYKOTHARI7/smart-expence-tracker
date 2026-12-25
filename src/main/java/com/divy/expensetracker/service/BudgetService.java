package com.divy.expensetracker.service;

import com.divy.expensetracker.model.Budget;
import com.divy.expensetracker.model.Transaction;
import com.divy.expensetracker.model.User;
import com.divy.expensetracker.repository.BudgetRepository;
import com.divy.expensetracker.repository.TransactionRepository;
import com.divy.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public BudgetService(BudgetRepository budgetRepository, TransactionRepository transactionRepository, UserRepository userRepository) {
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    public Budget saveOrUpdateBudget(String email, Budget input) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Optional<Budget> existing = budgetRepository.findByUserIdAndCategoryAndMonthAndYear(
                user.getId(), input.getCategory(), input.getMonth(), input.getYear()
        );

        Budget budget = existing.orElse(new Budget());
        budget.setUser(user);
        budget.setCategory(input.getCategory());
        budget.setLimitAmount(input.getLimitAmount());
        budget.setMonth(input.getMonth());
        budget.setYear(input.getYear());
        return budgetRepository.save(budget);
    }

    public List getBudgetProgress(String email, int month, int year) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Budget> budgets = budgetRepository.findByUserIdAndMonthAndYear(user.getId(), month, year);
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        List<Transaction> txList = transactionRepository.findByUserIdAndDateBetweenOrderByDateDesc(user.getId(), start, end);

        List result = new ArrayList<>();
        for (Budget b : budgets) {
            double spent = txList.stream()
                    .filter(t -> "EXPENSE".equalsIgnoreCase(t.getType()))
                    .filter(t -> "OVERALL".equalsIgnoreCase(b.getCategory()) || b.getCategory().equalsIgnoreCase(t.getCategory()))
                    .mapToDouble(Transaction::getAmount)
                    .sum();

            double percent = b.getLimitAmount() > 0 ? Math.round((spent / b.getLimitAmount()) * 100.0) : 0;
            String alert = percent >= 100 ? "EXCEEDED" : (percent >= 80 ? "WARNING" : "OK");

            Map<String, Object> item = new HashMap<>();
            item.put("id", b.getId());
            item.put("category", b.getCategory());
            item.put("limitAmount", b.getLimitAmount());
            item.put("spent", spent);
            item.put("remaining", b.getLimitAmount() - spent);
            item.put("percentUsed", percent);
            item.put("alertStatus", alert);
            result.add(item);
        }
        return result;
    }
}
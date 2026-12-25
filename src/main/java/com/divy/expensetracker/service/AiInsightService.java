package com.divy.expensetracker.service;

import com.divy.expensetracker.model.Transaction;
import com.divy.expensetracker.model.User;
import com.divy.expensetracker.repository.TransactionRepository;
import com.divy.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AiInsightService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public AiInsightService(TransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // Feature 37: AI-based Expense Categorization (keyword matching)
    public String suggestCategory(String title) {
        if (title == null || title.isBlank()) return "Other";
        String t = title.toLowerCase();

        if (t.matches(".*(swiggy|zomato|food|pizza|burger|cafe|coffee|restaurant|grocery|milk|vegetable).*")) {
            return "Food";
        } else if (t.matches(".*(uber|ola|rapido|petrol|diesel|fuel|train|irctc|flight|bus|metro|travel).*")) {
            return "Travel";
        } else if (t.matches(".*(rent|pg|hostel|maintenance|housing|broker).*")) {
            return "Housing";
        } else if (t.matches(".*(electricity|water|wifi|broadband|recharge|bill|jio|airtel|gas).*")) {
            return "Bills";
        } else if (t.matches(".*(amazon|flipkart|myntra|shopping|clothes|shoes|mall|shirt).*")) {
            return "Shopping";
        } else if (t.matches(".*(salary|stipend|freelance|bonus|refund|pocket money).*")) {
            return "Salary";
        }
        return "Other";
    }

    // Features 36, 38, 39, 40: Full Insights Dashboard Payload
    public Map<String, Object> generateInsights(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Transaction> allTx = transactionRepository.findByUserIdOrderByDateDesc(user.getId());
        List<Transaction> expenses = allTx.stream()
                .filter(t -> "EXPENSE".equalsIgnoreCase(t.getType()))
                .toList();

        LocalDate now = LocalDate.now();
        List<Transaction> currentMonthExpenses = expenses.stream()
                .filter(t -> t.getDate().getMonthValue() == now.getMonthValue()
                        && t.getDate().getYear() == now.getYear())
                .toList();

        double currentMonthSpent = currentMonthExpenses.stream()
                .mapToDouble(Transaction::getAmount).sum();

        // Feature 39: Monthly Expense Forecasting
        int dayOfMonth = Math.max(now.getDayOfMonth(), 1);
        int daysInMonth = now.lengthOfMonth();
        double dailyBurnRate = currentMonthSpent / dayOfMonth;
        double forecastedMonthlyExpense = Math.round(dailyBurnRate * daysInMonth * 100.0) / 100.0;

        // Feature 38: Unusual Spending Alerts (amount > 2x category average)
        Map<String, Double> catAvg = expenses.stream()
                .collect(Collectors.groupingBy(
                        Transaction::getCategory,
                        Collectors.averagingDouble(Transaction::getAmount)
                ));

        List<String> unusualAlerts = new ArrayList<>();
        for (Transaction tx : currentMonthExpenses) {
            double avg = catAvg.getOrDefault(tx.getCategory(), 0.0);
            if (avg > 0 && tx.getAmount() > avg * 2.0 && tx.getAmount() > 500) {
                unusualAlerts.add(String.format(
                        "Unusual %s spend: '%s' (₹%.0f) is more than 2x your average (₹%.0f).",
                        tx.getCategory(), tx.getTitle(), tx.getAmount(), avg
                ));
            }
        }

        // Feature 40: Personalized Budget Suggestions (top 2 categories)
        Map<String, Double> currentByCat = currentMonthExpenses.stream()
                .collect(Collectors.groupingBy(
                        Transaction::getCategory,
                        Collectors.summingDouble(Transaction::getAmount)
                ));

        List budgetSuggestions = currentByCat.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(2)
                .map(entry -> {
                    Map<String, Object> s = new HashMap<>();
                    double suggested = Math.round((entry.getValue() * 0.9) / 100.0) * 100.0;
                    s.put("category", entry.getKey());
                    s.put("currentSpent", entry.getValue());
                    s.put("suggestedBudget", Math.max(suggested, 500.0));
                    return s;
                })
                .toList();

        // Feature 36: Smart Spending Insights
        List<String> smartInsights = new ArrayList<>();
        if (currentByCat.isEmpty()) {
            smartInsights.add("Add a few expenses this month to unlock personalized spending insights.");
        } else {
            Map.Entry<String, Double> top = currentByCat.entrySet().stream()
                    .max(Map.Entry.comparingByValue()).orElse(null);
            if (top != null && currentMonthSpent > 0) {
                double pct = Math.round((top.getValue() / currentMonthSpent) * 100.0);
                smartInsights.add(String.format(
                        "Your top expense category this month is %s (₹%.0f, %.0f%% of total spending).",
                        top.getKey(), top.getValue(), pct
                ));
            }
            smartInsights.add(String.format(
                    "At your current pace of ₹%.0f/day, your projected total for this month is ₹%.0f.",
                    dailyBurnRate, forecastedMonthlyExpense
            ));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("dailyBurnRate", Math.round(dailyBurnRate * 100.0) / 100.0);
        response.put("forecastedMonthlyExpense", forecastedMonthlyExpense);
        response.put("unusualAlerts", unusualAlerts);
        response.put("budgetSuggestions", budgetSuggestions);
        response.put("smartInsights", smartInsights);
        return response;
    }
}
package com.divy.expensetracker.repository;

import com.divy.expensetracker.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByUserIdOrderByDateDesc(Long userId);
    List<Transaction> findByUserIdAndDateBetweenOrderByDateDesc(Long userId, LocalDate startDate, LocalDate endDate);
    List<Transaction> findByUserIdAndCategoryOrderByDateDesc(Long userId, String category);
    List<Transaction> findByUserIdAndTypeOrderByDateDesc(Long userId, String type);
    List<Transaction> findByUserIdAndTitleContainingIgnoreCaseOrderByDateDesc(Long userId, String keyword);
    List<Transaction> findByRecurringTrueAndNextDueDateLessThanEqual(LocalDate date);
}
package com.divy.expensetracker.repository;

import com.divy.expensetracker.model.DebtRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DebtRepository extends JpaRepository<DebtRecord, Long> {
    List<DebtRecord> findByUserIdOrderByDueDateAsc(Long userId);
    List<DebtRecord> findByUserIdAndType(Long userId, String type);
}
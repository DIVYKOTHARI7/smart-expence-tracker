package com.divy.expensetracker.service;

import com.divy.expensetracker.model.DebtRecord;
import com.divy.expensetracker.model.User;
import com.divy.expensetracker.repository.DebtRepository;
import com.divy.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DebtService {

    private final DebtRepository debtRepository;
    private final UserRepository userRepository;

    public DebtService(DebtRepository debtRepository, UserRepository userRepository) {
        this.debtRepository = debtRepository;
        this.userRepository = userRepository;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<DebtRecord> getAll(String email) {
        return debtRepository.findByUserIdOrderByDueDateAsc(getUser(email).getId());
    }

    public DebtRecord addDebt(String email, DebtRecord record) {
        record.setUser(getUser(email));
        record.setRepaidAmount(record.getRepaidAmount() != null ? record.getRepaidAmount() : 0.0);
        record.setSettled(record.getRepaidAmount() >= record.getTotalAmount());
        return debtRepository.save(record);
    }

    public DebtRecord recordRepayment(String email, Long id, Double paymentAmount) {
        User user = getUser(email);
        DebtRecord record = debtRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Debt record not found"));

        if (!record.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access");
        }

        double newRepaid = record.getRepaidAmount() + paymentAmount;
        record.setRepaidAmount(Math.min(newRepaid, record.getTotalAmount()));
        if (record.getRepaidAmount() >= record.getTotalAmount()) {
            record.setSettled(true);
        }
        return debtRepository.save(record);
    }

    public void deleteDebt(String email, Long id) {
        User user = getUser(email);
        DebtRecord record = debtRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Debt record not found"));

        if (!record.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access");
        }
        debtRepository.delete(record);
    }
}
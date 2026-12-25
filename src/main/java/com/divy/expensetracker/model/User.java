package com.divy.expensetracker.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @Email
    @NotBlank
    @Column(unique = true, nullable = false)
    private String email;

    @NotBlank
    private String password; // Stored as BCrypt hash

    // Features 14 & 19: Opening Cash & Bank Balances
    private Double openingCashBalance = 0.0;
    private Double openingBankBalance = 0.0;

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Double getOpeningCashBalance() { return openingCashBalance; }
    public void setOpeningCashBalance(Double openingCashBalance) { this.openingCashBalance = openingCashBalance; }
    public Double getOpeningBankBalance() { return openingBankBalance; }
    public void setOpeningBankBalance(Double openingBankBalance) { this.openingBankBalance = openingBankBalance; }
}
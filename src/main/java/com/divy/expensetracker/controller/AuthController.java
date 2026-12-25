package com.divy.expensetracker.controller;

import com.divy.expensetracker.config.JwtUtil;
import com.divy.expensetracker.model.User;
import com.divy.expensetracker.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // Feature 1: User Registration
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Email already registered"));
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setOpeningCashBalance(user.getOpeningCashBalance() != null ? user.getOpeningCashBalance() : 0.0);
        user.setOpeningBankBalance(user.getOpeningBankBalance() != null ? user.getOpeningBankBalance() : 0.0);

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getEmail());

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("name", saved.getName());
        response.put("email", saved.getEmail());
        response.put("openingCashBalance", saved.getOpeningCashBalance());
        response.put("openingBankBalance", saved.getOpeningBankBalance());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Feature 2: User Login
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        String email = credentials.get("email");
        String password = credentials.get("password");

        Optional<User> optUser = userRepository.findByEmail(email);
        if (optUser.isEmpty() || !passwordEncoder.matches(password, optUser.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        User user = optUser.get();
        String token = jwtUtil.generateToken(user.getEmail());

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("name", user.getName());
        response.put("email", user.getEmail());
        response.put("openingCashBalance", user.getOpeningCashBalance());
        response.put("openingBankBalance", user.getOpeningBankBalance());
        return ResponseEntity.ok(response);
    }

    // Features 14 & 19: Update opening Cash & Bank balances
    @PutMapping("/balances")
    public ResponseEntity<?> updateBalances(Authentication auth, @RequestBody Map<String, Double> body) {
        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (body.containsKey("openingCashBalance")) {
            user.setOpeningCashBalance(body.get("openingCashBalance"));
        }
        if (body.containsKey("openingBankBalance")) {
            user.setOpeningBankBalance(body.get("openingBankBalance"));
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of(
            "openingCashBalance", user.getOpeningCashBalance(),
            "openingBankBalance", user.getOpeningBankBalance()
        ));
    }
}
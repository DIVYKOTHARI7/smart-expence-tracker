package com.divy.expensetracker.controller;

import com.divy.expensetracker.service.AiInsightService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/insights")
@CrossOrigin(origins = "*")
public class InsightController {

    private final AiInsightService aiInsightService;

    public InsightController(AiInsightService aiInsightService) {
        this.aiInsightService = aiInsightService;
    }

    // Features 36, 38, 39, 40
    @GetMapping
    public ResponseEntity getInsights(Authentication auth) {
        return ResponseEntity.ok(aiInsightService.generateInsights(auth.getName()));
    }

    // Feature 37: Auto-categorize from title
    @GetMapping("/categorize")
    public ResponseEntity categorize(@RequestParam String title) {
        return ResponseEntity.ok(Map.of("category", aiInsightService.suggestCategory(title)));
    }
}
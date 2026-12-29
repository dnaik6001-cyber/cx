package com.finpilot.budget.controller;

import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.security.AccessTokenPrincipal;
import com.finpilot.budget.dto.BudgetOverviewResponse;
import com.finpilot.budget.dto.BudgetRequest;
import com.finpilot.budget.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {
    private final BudgetService service;
    public BudgetController(BudgetService service) { this.service = service; }

    @GetMapping("/overview")
    public BudgetOverviewResponse overview(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                           @RequestParam(required = false) String month) {
        return service.getOverview(principal.userId(), parseMonth(month));
    }

    @PutMapping
    public BudgetOverviewResponse save(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                       @Valid @RequestBody BudgetRequest request) {
        return service.saveBudget(principal.userId(), request);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                       @RequestParam(required = false) String month) {
        service.deleteBudget(principal.userId(), parseMonth(month));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/alerts/{alertId}/acknowledge")
    public ResponseEntity<Void> acknowledge(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                            @PathVariable UUID alertId) {
        service.acknowledgeAlert(principal.userId(), alertId);
        return ResponseEntity.noContent().build();
    }

    private YearMonth parseMonth(String value) {
        if (value == null || value.isBlank()) return YearMonth.now();
        try { return YearMonth.parse(value); }
        catch (DateTimeParseException exception) {
            throw new InvalidRequestException("Month must use the YYYY-MM format");
        }
    }
}

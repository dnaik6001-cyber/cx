package com.finpilot.expense.controller;

import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.security.AccessTokenPrincipal;
import com.finpilot.expense.dto.*;
import com.finpilot.expense.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;

@RestController
@RequestMapping("/api/v1/expenses")
public class ExpenseController {
    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<ExpenseCategoryResponse> categories() { return service.getCategories(); }

    @GetMapping("/overview")
    public ExpenseOverviewResponse overview(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                            @RequestParam(required = false) String month) {
        return service.getOverview(principal.userId(), parseMonth(month, YearMonth.now()));
    }

    @GetMapping("/history")
    public List<ExpenseRecordResponse> history(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                               @RequestParam(required = false) String fromMonth,
                                               @RequestParam(required = false) String toMonth) {
        YearMonth to = parseMonth(toMonth, YearMonth.now());
        YearMonth from = parseMonth(fromMonth, to.minusMonths(11));
        return service.getHistory(principal.userId(), from, to);
    }

    @PostMapping("/one-time")
    public ResponseEntity<ExpenseRecordResponse> create(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                                         @Valid @RequestBody ExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createExpense(principal.userId(), request));
    }

    @PutMapping("/one-time/{expenseId}")
    public ExpenseRecordResponse update(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                        @PathVariable UUID expenseId, @Valid @RequestBody ExpenseRequest request) {
        return service.updateExpense(principal.userId(), expenseId, request);
    }

    @DeleteMapping("/one-time/{expenseId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                       @PathVariable UUID expenseId) {
        service.deleteExpense(principal.userId(), expenseId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/recurring")
    public ResponseEntity<RecurringExpenseResponse> createRecurring(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                                                    @Valid @RequestBody RecurringExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createRecurring(principal.userId(), request));
    }

    @PutMapping("/recurring/{scheduleId}")
    public RecurringExpenseResponse updateRecurring(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                                    @PathVariable UUID scheduleId,
                                                    @Valid @RequestBody RecurringExpenseRequest request) {
        return service.updateRecurring(principal.userId(), scheduleId, request);
    }

    @DeleteMapping("/recurring/{scheduleId}")
    public ResponseEntity<Void> deleteRecurring(@AuthenticationPrincipal AccessTokenPrincipal principal,
                                                @PathVariable UUID scheduleId) {
        service.deleteRecurring(principal.userId(), scheduleId);
        return ResponseEntity.noContent().build();
    }

    private YearMonth parseMonth(String value, YearMonth defaultValue) {
        if (value == null || value.isBlank()) return defaultValue;
        try { return YearMonth.parse(value); }
        catch (DateTimeParseException exception) { throw new InvalidRequestException("Month must use the YYYY-MM format"); }
    }
}

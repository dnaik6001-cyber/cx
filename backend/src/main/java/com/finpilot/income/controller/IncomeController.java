package com.finpilot.income.controller;

import com.finpilot.auth.security.AccessTokenPrincipal;
import com.finpilot.income.dto.IncomeOverviewResponse;
import com.finpilot.income.dto.IncomeRecordResponse;
import com.finpilot.income.dto.IncomeRequest;
import com.finpilot.income.dto.IncomeSourceResponse;
import com.finpilot.income.dto.RecurringIncomeRequest;
import com.finpilot.income.dto.RecurringIncomeResponse;
import com.finpilot.income.service.IncomeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/income")
public class IncomeController {

    private final IncomeService incomeService;

    public IncomeController(IncomeService incomeService) {
        this.incomeService = incomeService;
    }

    @GetMapping("/sources")
    public List<IncomeSourceResponse> getSources() {
        return incomeService.getSources();
    }

    @GetMapping("/overview")
    public IncomeOverviewResponse getOverview(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @RequestParam(required = false) String month
    ) {
        return incomeService.getOverview(principal.userId(), parseMonth(month, YearMonth.now()));
    }

    @GetMapping("/history")
    public List<IncomeRecordResponse> getHistory(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @RequestParam(required = false) String fromMonth,
            @RequestParam(required = false) String toMonth
    ) {
        YearMonth currentMonth = YearMonth.now();
        YearMonth to = parseMonth(toMonth, currentMonth);
        YearMonth from = parseMonth(fromMonth, to.minusMonths(11));
        return incomeService.getHistory(principal.userId(), from, to);
    }

    @PostMapping("/one-time")
    public ResponseEntity<IncomeRecordResponse> createIncome(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @Valid @RequestBody IncomeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(incomeService.createIncome(principal.userId(), request));
    }

    @PutMapping("/one-time/{incomeId}")
    public IncomeRecordResponse updateIncome(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @PathVariable UUID incomeId,
            @Valid @RequestBody IncomeRequest request
    ) {
        return incomeService.updateIncome(principal.userId(), incomeId, request);
    }

    @DeleteMapping("/one-time/{incomeId}")
    public ResponseEntity<Void> deleteIncome(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @PathVariable UUID incomeId
    ) {
        incomeService.deleteIncome(principal.userId(), incomeId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/recurring")
    public ResponseEntity<RecurringIncomeResponse> createRecurringIncome(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @Valid @RequestBody RecurringIncomeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(incomeService.createRecurringIncome(principal.userId(), request));
    }

    @PutMapping("/recurring/{recurringId}")
    public RecurringIncomeResponse updateRecurringIncome(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @PathVariable UUID recurringId,
            @Valid @RequestBody RecurringIncomeRequest request
    ) {
        return incomeService.updateRecurringIncome(principal.userId(), recurringId, request);
    }

    @DeleteMapping("/recurring/{recurringId}")
    public ResponseEntity<Void> deleteRecurringIncome(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @PathVariable UUID recurringId
    ) {
        incomeService.deleteRecurringIncome(principal.userId(), recurringId);
        return ResponseEntity.noContent().build();
    }

    private YearMonth parseMonth(String value, YearMonth defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException exception) {
            throw new com.finpilot.auth.exception.InvalidRequestException(
                    "Month must use the YYYY-MM format"
            );
        }
    }
}

package com.finpilot.budget.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.budget.dto.BudgetRequest;
import com.finpilot.budget.dto.CategoryLimitRequest;
import com.finpilot.budget.entity.Budget;
import com.finpilot.budget.repository.BudgetAlertRepository;
import com.finpilot.budget.repository.BudgetCategoryRepository;
import com.finpilot.budget.repository.BudgetRepository;
import com.finpilot.expense.model.ExpenseCategory;
import com.finpilot.expense.repository.ExpenseEntryRepository;
import com.finpilot.onboarding.entity.FinancialProfile;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BudgetServiceTest {
    private final BudgetRepository budgetRepository = mock(BudgetRepository.class);
    private final BudgetCategoryRepository categoryRepository = mock(BudgetCategoryRepository.class);
    private final BudgetAlertRepository alertRepository = mock(BudgetAlertRepository.class);
    private final ExpenseEntryRepository expenseRepository = mock(ExpenseEntryRepository.class);
    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final FinancialProfileRepository profileRepository = mock(FinancialProfileRepository.class);
    private final BudgetService service = new BudgetService(
            budgetRepository, categoryRepository, alertRepository,
            expenseRepository, userRepository, profileRepository);

    @Test
    void rejectsDuplicateCategoryLimits() {
        UUID userId = UUID.randomUUID();
        assertThrows(InvalidRequestException.class, () -> service.saveBudget(
                userId,
                new BudgetRequest(
                        YearMonth.now(),
                        new BigDecimal("50000"),
                        false,
                        new BigDecimal("80"),
                        List.of(
                                new CategoryLimitRequest(ExpenseCategory.FOOD, new BigDecimal("10000")),
                                new CategoryLimitRequest(ExpenseCategory.FOOD, new BigDecimal("12000"))
                        )
                )
        ));
    }

    @Test
    void rejectsMissingBudgetAndUnknownUser() {
        UUID userId = UUID.randomUUID();
        YearMonth month = YearMonth.now();
        when(budgetRepository.findByUser_IdAndMonth(userId, month.atDay(1))).thenReturn(Optional.empty());

        assertThrows(InvalidRequestException.class, () -> service.getOverview(userId, month));

        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.saveBudget(
                userId,
                new BudgetRequest(
                        month,
                        new BigDecimal("50000"),
                        false,
                        new BigDecimal("80"),
                        List.of(new CategoryLimitRequest(ExpenseCategory.FOOD, new BigDecimal("10000")))
                )
        ));
    }

    @Test
    void createsBudgetWithProfileCurrency() {
        UUID userId = UUID.randomUUID();
        YearMonth month = YearMonth.now();
        UserAccount user = mock(UserAccount.class);
        FinancialProfile profile = mock(FinancialProfile.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        when(profile.getCurrencyCode()).thenReturn("INR");
        when(budgetRepository.findByUser_IdAndMonth(userId, month.atDay(1))).thenReturn(Optional.empty());
        Budget budget = mock(Budget.class);
        when(budget.getId()).thenReturn(UUID.randomUUID());
        when(budget.getCurrencyCode()).thenReturn("INR");
        when(budget.getTotalLimit()).thenReturn(new BigDecimal("50000"));
        when(budget.getAlertThreshold()).thenReturn(new BigDecimal("80"));
        when(budget.getMonth()).thenReturn(month.atDay(1));
        when(budget.isRolloverEnabled()).thenReturn(false);
        when(budgetRepository.saveAndFlush(any(Budget.class))).thenReturn(budget);
        when(budgetRepository.findByUser_IdAndMonth(userId, month.atDay(1)))
                .thenReturn(Optional.empty(), Optional.of(budget));
        when(expenseRepository.sumAmountByUserAndDate(any(), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(categoryRepository.findByBudget_Id(budget.getId())).thenReturn(List.of());
        when(alertRepository.findByUser_IdAndBudget_IdAndAcknowledgedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(List.of());

        var response = service.saveBudget(
                userId,
                new BudgetRequest(
                        month,
                        new BigDecimal("50000"),
                        false,
                        new BigDecimal("80"),
                        List.of()
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals("INR", response.currencyCode());
        verify(budgetRepository).saveAndFlush(any(Budget.class));
    }
}

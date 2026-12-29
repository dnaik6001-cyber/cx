package com.finpilot.expense.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.expense.dto.ExpenseRequest;
import com.finpilot.expense.dto.RecurringExpenseRequest;
import com.finpilot.expense.entity.ExpenseEntry;
import com.finpilot.expense.model.ExpenseCategory;
import com.finpilot.expense.repository.*;
import com.finpilot.onboarding.entity.FinancialProfile;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ExpenseServiceTest {
    private final ExpenseEntryRepository expenseRepository = mock(ExpenseEntryRepository.class);
    private final RecurringExpenseRepository recurringRepository = mock(RecurringExpenseRepository.class);
    private final ExpenseCategoryRepository categoryRepository = mock(ExpenseCategoryRepository.class);
    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final FinancialProfileRepository profileRepository = mock(FinancialProfileRepository.class);
    private final ExpenseService service = new ExpenseService(
            expenseRepository, recurringRepository, categoryRepository, userRepository, profileRepository);

    @BeforeEach
    void setUp() {
        when(categoryRepository.existsById(anyString())).thenReturn(true);
    }

    @Test
    void createsExpenseWithTokenUserAndProfileCurrency() {
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        FinancialProfile profile = mock(FinancialProfile.class);
        when(user.getId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        when(profile.getCurrencyCode()).thenReturn("INR");
        when(expenseRepository.save(any(ExpenseEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.createExpense(userId, new ExpenseRequest(
                ExpenseCategory.FOOD, "Lunch", new BigDecimal("125.50"), LocalDate.now().minusDays(1)));

        var captor = org.mockito.ArgumentCaptor.forClass(ExpenseEntry.class);
        verify(expenseRepository).save(captor.capture());
        assertEquals(userId, captor.getValue().getUserId());
        assertEquals("INR", captor.getValue().getCurrencyCode());
        assertEquals("125.50", response.amount());
        assertFalse(response.recurring());
    }

    @Test
    void rejectsFutureExpenseAndFutureReportMonth() {
        assertThrows(InvalidRequestException.class, () -> service.createExpense(
                UUID.randomUUID(),
                new ExpenseRequest(ExpenseCategory.FOOD, "Future", BigDecimal.ONE, LocalDate.now().plusDays(1))));
        assertThrows(InvalidRequestException.class, () ->
                service.getOverview(UUID.randomUUID(), YearMonth.now().plusMonths(1)));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void rejectsInvalidRecurringRangeAndUnknownUserOwnership() {
        UUID userId = UUID.randomUUID();
        assertThrows(InvalidRequestException.class, () -> service.createRecurring(
                userId,
                new RecurringExpenseRequest(ExpenseCategory.HOUSING, "Rent", new BigDecimal("1000"),
                        LocalDate.now(), LocalDate.now().minusDays(1))));

        UUID expenseId = UUID.randomUUID();
        when(expenseRepository.findByIdAndUser_IdAndRecurringScheduleIsNull(expenseId, userId))
                .thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.deleteExpense(userId, expenseId));
        verify(expenseRepository).findByIdAndUser_IdAndRecurringScheduleIsNull(expenseId, userId);
    }
}

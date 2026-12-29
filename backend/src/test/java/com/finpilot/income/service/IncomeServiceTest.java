package com.finpilot.income.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.income.dto.IncomeRequest;
import com.finpilot.income.entity.IncomeEntry;
import com.finpilot.income.entity.RecurringIncome;
import com.finpilot.income.model.IncomeSource;
import com.finpilot.income.repository.IncomeEntryRepository;
import com.finpilot.income.repository.IncomeSourceRepository;
import com.finpilot.income.repository.RecurringIncomeRepository;
import com.finpilot.onboarding.entity.FinancialProfile;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IncomeServiceTest {

    private final IncomeEntryRepository incomeRepository = mock(IncomeEntryRepository.class);
    private final RecurringIncomeRepository recurringRepository = mock(RecurringIncomeRepository.class);
    private final IncomeSourceRepository sourceRepository = mock(IncomeSourceRepository.class);
    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final FinancialProfileRepository financialProfileRepository =
            mock(FinancialProfileRepository.class);
    private final IncomeService incomeService = new IncomeService(
            incomeRepository,
            recurringRepository,
            sourceRepository,
            userRepository,
            financialProfileRepository
    );

    @BeforeEach
    void setUp() {
        when(sourceRepository.existsById(anyString())).thenReturn(true);
    }

    @Test
    void createsOneTimeIncomeWithTheTokenUserAndOnboardingCurrency() {
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(userId);
        FinancialProfile profile = mock(FinancialProfile.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(financialProfileRepository.findById(userId)).thenReturn(Optional.of(profile));
        when(profile.getCurrencyCode()).thenReturn("INR");
        when(incomeRepository.save(any(IncomeEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDate incomeDate = LocalDate.now().minusDays(1);
        var response = incomeService.createIncome(
                userId,
                new IncomeRequest(
                        IncomeSource.SALARY,
                        "Monthly salary",
                        new BigDecimal("125000.50"),
                        incomeDate
                )
        );

        var entry = org.mockito.ArgumentCaptor.forClass(IncomeEntry.class);
        verify(incomeRepository).save(entry.capture());
        assertEquals(userId, entry.getValue().getUserId());
        assertEquals("INR", entry.getValue().getCurrencyCode());
        assertEquals("125000.50", response.amount());
        assertEquals(incomeDate, response.incomeDate());
        assertEquals(false, response.recurring());
    }

    @Test
    void rejectsIncomeForAnAccountWithoutAnOnboardingCurrency() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(mock(UserAccount.class)));
        when(financialProfileRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(
                InvalidRequestException.class,
                () -> incomeService.createIncome(
                        userId,
                        new IncomeRequest(
                                IncomeSource.SALARY,
                                "Monthly salary",
                                new BigDecimal("125000.50"),
                                LocalDate.now().minusDays(1)
                        )
                )
        );
        verify(incomeRepository, never()).save(any());
    }

    @Test
    void rejectsFutureOneTimeIncome() {
        assertThrows(
                InvalidRequestException.class,
                () -> incomeService.createIncome(
                        UUID.randomUUID(),
                        new IncomeRequest(
                                IncomeSource.SALARY,
                                "Future salary",
                                BigDecimal.ONE,
                                LocalDate.now().plusDays(1)
                        )
                )
        );
        verify(userRepository, never()).findById(any());
    }

    @Test
    void deletesOnlyOneTimeIncomeOwnedByTheTokenUser() {
        UUID userId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();
        when(incomeRepository.findByIdAndUser_IdAndRecurringScheduleIsNull(entryId, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                com.finpilot.auth.exception.ResourceNotFoundException.class,
                () -> incomeService.deleteIncome(userId, entryId)
        );

        verify(incomeRepository).findByIdAndUser_IdAndRecurringScheduleIsNull(entryId, userId);
        verify(incomeRepository, never()).delete(any());
    }

    @Test
    void rejectsReportsForFutureMonths() {
        assertThrows(
                InvalidRequestException.class,
                () -> incomeService.getOverview(UUID.randomUUID(), YearMonth.now().plusMonths(1))
        );
        verify(recurringRepository, never()).findOverlappingRange(any(), any(), any());
    }

    @Test
    void materializesRecurringScheduleOccurrencesUsingUniqueDatabaseRows() {
        UUID userId = UUID.randomUUID();
        UUID scheduleId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        FinancialProfile profile = mock(FinancialProfile.class);
        RecurringIncome schedule = mock(RecurringIncome.class);
        when(schedule.getId()).thenReturn(scheduleId);
        when(schedule.getUserId()).thenReturn(userId);
        when(schedule.getSource()).thenReturn(IncomeSource.SALARY);
        when(schedule.getDescription()).thenReturn("Monthly salary");
        when(schedule.getAmount()).thenReturn(new BigDecimal("1000.00"));
        when(schedule.getCurrencyCode()).thenReturn("INR");
        when(schedule.getStartDate()).thenReturn(LocalDate.now().minusMonths(2).withDayOfMonth(1));
        when(schedule.getEndDate()).thenReturn(null);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(financialProfileRepository.findById(userId)).thenReturn(Optional.of(profile));
        when(profile.getCurrencyCode()).thenReturn("INR");
        when(recurringRepository.findOverlappingRange(eq(userId), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(schedule));
        when(recurringRepository.findByUser_IdOrderByStartDateDescCreatedAtDesc(eq(userId), any(Pageable.class)))
                .thenReturn(List.of(schedule));
        when(incomeRepository.findForReport(eq(userId), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());

        incomeService.getOverview(userId, YearMonth.now());
        incomeService.getOverview(userId, YearMonth.now());

        var occurrence = org.mockito.ArgumentCaptor.forClass(LocalDate.class);
        LocalDate startDate = LocalDate.now().minusMonths(2).withDayOfMonth(1);
        int months = Math.toIntExact(YearMonth.from(startDate).until(YearMonth.now(), ChronoUnit.MONTHS)) + 1;
        verify(incomeRepository, org.mockito.Mockito.times(months * 2)).insertRecurringOccurrence(
                any(UUID.class),
                eq(userId),
                eq(scheduleId),
                eq(IncomeSource.SALARY.name()),
                eq("Monthly salary"),
                eq(new BigDecimal("1000.00")),
                eq("INR"),
                occurrence.capture()
        );
        assertEquals(
                occurrence.getAllValues().subList(0, months),
                occurrence.getAllValues().subList(months, months * 2)
        );
    }
}

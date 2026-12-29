package com.finpilot.income.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.income.dto.IncomeOverviewResponse;
import com.finpilot.income.dto.IncomeRecordResponse;
import com.finpilot.income.dto.IncomeRequest;
import com.finpilot.income.dto.IncomeSourceResponse;
import com.finpilot.income.dto.IncomeSourceTotal;
import com.finpilot.income.dto.MonthlyIncomeTotal;
import com.finpilot.income.dto.RecurringIncomeRequest;
import com.finpilot.income.dto.RecurringIncomeResponse;
import com.finpilot.income.entity.IncomeEntry;
import com.finpilot.income.entity.IncomeSourceEntity;
import com.finpilot.income.entity.RecurringIncome;
import com.finpilot.income.model.IncomeSource;
import com.finpilot.income.repository.IncomeEntryRepository;
import com.finpilot.income.repository.IncomeSourceRepository;
import com.finpilot.income.repository.RecurringIncomeRepository;
import com.finpilot.onboarding.entity.FinancialProfile;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class IncomeService {

    private static final int OVERVIEW_MONTHS = 12;
    private static final int MAX_HISTORY_MONTHS = 12;
    private static final int MAX_HISTORY_ITEMS = 200;
    private static final int MAX_RECURRING_SCHEDULES = 200;

    private final IncomeEntryRepository incomeRepository;
    private final RecurringIncomeRepository recurringRepository;
    private final IncomeSourceRepository sourceRepository;
    private final UserAccountRepository userRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public IncomeService(
            IncomeEntryRepository incomeRepository,
            RecurringIncomeRepository recurringRepository,
            IncomeSourceRepository sourceRepository,
            UserAccountRepository userRepository,
            FinancialProfileRepository financialProfileRepository
    ) {
        this.incomeRepository = incomeRepository;
        this.recurringRepository = recurringRepository;
        this.sourceRepository = sourceRepository;
        this.userRepository = userRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<IncomeSourceResponse> getSources() {
        return sourceRepository.findAll().stream()
                .sorted(Comparator.comparing(IncomeSourceEntity::getId))
                .map(source -> new IncomeSourceResponse(source.getId(), source.getDisplayName()))
                .toList();
    }

    @Transactional
    public IncomeOverviewResponse getOverview(UUID userId, YearMonth selectedMonth) {
        YearMonth currentMonth = YearMonth.now();
        if (selectedMonth.isAfter(currentMonth)) {
            throw new InvalidRequestException("Income reports cannot be requested for a future month");
        }
        if (selectedMonth.isBefore(currentMonth.minusYears(10))) {
            throw new InvalidRequestException("Income reports are limited to the last 10 years");
        }

        YearMonth firstMonth = selectedMonth.minusMonths(OVERVIEW_MONTHS - 1L);
        LocalDate from = firstMonth.atDay(1);
        LocalDate to = selectedMonth.atEndOfMonth();
        materializeRecurringIncome(userId, from, to);
        List<IncomeEntry> entries = incomeRepository.findForReport(userId, from, to);
        FinancialProfile financialProfile = getFinancialProfile(userId);

        Map<YearMonth, BigDecimal> monthlyAmounts = new java.util.LinkedHashMap<>();
        for (int index = 0; index < OVERVIEW_MONTHS; index++) {
            monthlyAmounts.put(firstMonth.plusMonths(index), BigDecimal.ZERO);
        }
        Map<IncomeSource, BigDecimal> sourceAmounts = new EnumMap<>(IncomeSource.class);
        for (IncomeSource source : IncomeSource.values()) {
            sourceAmounts.put(source, BigDecimal.ZERO);
        }
        BigDecimal selectedMonthTotal = BigDecimal.ZERO;
        for (IncomeEntry entry : entries) {
            YearMonth entryMonth = YearMonth.from(entry.getIncomeDate());
            monthlyAmounts.computeIfPresent(
                    entryMonth,
                    (month, amount) -> amount.add(entry.getAmount())
            );
            sourceAmounts.compute(
                    entry.getSource(),
                    (source, amount) -> amount.add(entry.getAmount())
            );
            if (entryMonth.equals(selectedMonth)) {
                selectedMonthTotal = selectedMonthTotal.add(entry.getAmount());
            }
        }

        List<IncomeRecordResponse> recentIncome = entries.stream()
                .sorted(Comparator.comparing(IncomeEntry::getIncomeDate).reversed())
                .limit(10)
                .map(this::toRecordResponse)
                .toList();
        List<RecurringIncomeResponse> recurringSchedules =
                recurringRepository.findByUser_IdOrderByStartDateDescCreatedAtDesc(
                                userId, PageRequest.of(0, MAX_RECURRING_SCHEDULES))
                        .stream()
                        .map(this::toRecurringResponse)
                        .toList();

        return new IncomeOverviewResponse(
                selectedMonth.toString(),
                financialProfile.getCurrencyCode(),
                selectedMonthTotal.toPlainString(),
                sourceAmounts.entrySet().stream()
                        .map(entry -> new IncomeSourceTotal(
                                entry.getKey().name(),
                                sourceName(entry.getKey()),
                                entry.getValue().toPlainString()
                        ))
                        .toList(),
                monthlyAmounts.entrySet().stream()
                        .map(entry -> new MonthlyIncomeTotal(
                                entry.getKey().toString(),
                                entry.getValue().toPlainString()
                        ))
                        .toList(),
                recentIncome,
                recurringSchedules
        );
    }

    @Transactional
    public List<IncomeRecordResponse> getHistory(UUID userId, YearMonth fromMonth, YearMonth toMonth) {
        validateHistoryRange(fromMonth, toMonth);
        LocalDate from = fromMonth.atDay(1);
        LocalDate to = toMonth.atEndOfMonth();
        materializeRecurringIncome(userId, from, to);
        return incomeRepository.findByUser_IdAndIncomeDateBetweenOrderByIncomeDateDescCreatedAtDesc(
                        userId, from, to, PageRequest.of(0, MAX_HISTORY_ITEMS))
                .stream()
                .map(this::toRecordResponse)
                .toList();
    }

    @Transactional
    public IncomeRecordResponse createIncome(UUID userId, IncomeRequest request) {
        if (request.incomeDate().isAfter(LocalDate.now())) {
            throw new InvalidRequestException("Income date cannot be in the future");
        }
        UserAccount user = getUser(userId);
        String currencyCode = getFinancialProfile(userId).getCurrencyCode();
        requireSource(request.source());
        IncomeEntry entry = new IncomeEntry(
                user,
                request.source(),
                request.description().trim(),
                request.amount(),
                currencyCode,
                request.incomeDate()
        );
        return toRecordResponse(incomeRepository.save(entry));
    }

    @Transactional
    public IncomeRecordResponse updateIncome(UUID userId, UUID incomeId, IncomeRequest request) {
        if (request.incomeDate().isAfter(LocalDate.now())) {
            throw new InvalidRequestException("Income date cannot be in the future");
        }
        IncomeEntry entry = incomeRepository.findByIdAndUser_IdAndRecurringScheduleIsNull(incomeId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        requireSource(request.source());
        entry.update(
                request.source(),
                request.description().trim(),
                request.amount(),
                getFinancialProfile(userId).getCurrencyCode(),
                request.incomeDate()
        );
        return toRecordResponse(entry);
    }

    @Transactional
    public void deleteIncome(UUID userId, UUID incomeId) {
        IncomeEntry entry = incomeRepository.findByIdAndUser_IdAndRecurringScheduleIsNull(incomeId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        incomeRepository.delete(entry);
    }

    @Transactional
    public RecurringIncomeResponse createRecurringIncome(UUID userId, RecurringIncomeRequest request) {
        UserAccount user = getUser(userId);
        String currencyCode = getFinancialProfile(userId).getCurrencyCode();
        requireSource(request.source());
        RecurringIncome schedule = new RecurringIncome(
                user,
                request.source(),
                request.description().trim(),
                request.amount(),
                currencyCode,
                request.startDate(),
                request.endDate()
        );
        schedule = recurringRepository.saveAndFlush(schedule);
        materializeSchedule(schedule, request.startDate(), LocalDate.now());
        return toRecurringResponse(schedule);
    }

    @Transactional
    public RecurringIncomeResponse updateRecurringIncome(
            UUID userId,
            UUID recurringId,
            RecurringIncomeRequest request
    ) {
        RecurringIncome schedule = recurringRepository.findByIdAndUser_Id(recurringId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        if (!schedule.isActive()) {
            throw new InvalidRequestException("An inactive recurring income schedule cannot be edited");
        }
        materializeSchedule(schedule, schedule.getStartDate(), LocalDate.now());
        requireSource(request.source());
        schedule.updateDetails(
                request.source(),
                request.description().trim(),
                request.amount(),
                getFinancialProfile(userId).getCurrencyCode(),
                request.startDate(),
                request.endDate()
        );
        materializeSchedule(schedule, request.startDate(), LocalDate.now());
        return toRecurringResponse(schedule);
    }

    @Transactional
    public void deleteRecurringIncome(UUID userId, UUID recurringId) {
        RecurringIncome schedule = recurringRepository.findByIdAndUser_Id(recurringId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        if (schedule.isActive()) {
            materializeSchedule(schedule, schedule.getStartDate(), LocalDate.now());
            schedule.deactivate(LocalDate.now());
        }
    }

    private void materializeRecurringIncome(UUID userId, LocalDate from, LocalDate to) {
        LocalDate through = to.isAfter(LocalDate.now()) ? LocalDate.now() : to;
        if (from.isAfter(through)) {
            return;
        }
        for (RecurringIncome schedule : recurringRepository.findOverlappingRange(userId, from, through)) {
            materializeSchedule(schedule, from, through);
        }
    }

    private void materializeSchedule(RecurringIncome schedule, LocalDate from, LocalDate to) {
        LocalDate through = to.isAfter(LocalDate.now()) ? LocalDate.now() : to;
        LocalDate effectiveStart = from.isAfter(schedule.getStartDate()) ? from : schedule.getStartDate();
        if (schedule.getEndDate() != null && schedule.getEndDate().isBefore(through)) {
            through = schedule.getEndDate();
        }
        if (effectiveStart.isAfter(through)) {
            return;
        }

        int occurrenceDay = schedule.getStartDate().getDayOfMonth();
        YearMonth month = YearMonth.from(effectiveStart);
        YearMonth lastMonth = YearMonth.from(through);
        while (!month.isAfter(lastMonth)) {
            LocalDate occurrence = month.atDay(Math.min(occurrenceDay, month.lengthOfMonth()));
            if (!occurrence.isBefore(schedule.getStartDate())
                    && !occurrence.isBefore(effectiveStart)
                    && !occurrence.isAfter(through)
                    && (schedule.getEndDate() == null || !occurrence.isAfter(schedule.getEndDate()))) {
                incomeRepository.insertRecurringOccurrence(
                        UUID.randomUUID(),
                        schedule.getUserId(),
                        schedule.getId(),
                        schedule.getSource().name(),
                        schedule.getDescription(),
                        schedule.getAmount(),
                        schedule.getCurrencyCode(),
                        occurrence
                );
            }
            month = month.plusMonths(1);
        }
    }

    private void validateHistoryRange(YearMonth fromMonth, YearMonth toMonth) {
        if (fromMonth.isAfter(toMonth)) {
            throw new InvalidRequestException("History start month must not be after end month");
        }
        if (fromMonth.until(toMonth, java.time.temporal.ChronoUnit.MONTHS) >= MAX_HISTORY_MONTHS) {
            throw new InvalidRequestException("Income history can be requested for up to 12 months at a time");
        }
        if (toMonth.isAfter(YearMonth.now())) {
            throw new InvalidRequestException("Income history cannot be requested for a future month");
        }
    }

    private void requireSource(IncomeSource source) {
        if (!sourceRepository.existsById(source.name())) {
            throw new InvalidRequestException("Income source is not supported");
        }
    }

    private UserAccount getUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
    }

    private FinancialProfile getFinancialProfile(UUID userId) {
        return financialProfileRepository.findById(userId)
                .orElseThrow(() -> new InvalidRequestException(
                        "Complete your financial profile before adding income"
                ));
    }

    private IncomeRecordResponse toRecordResponse(IncomeEntry entry) {
        return new IncomeRecordResponse(
                entry.getId(),
                entry.getSource().name(),
                sourceName(entry.getSource()),
                entry.getDescription(),
                entry.getAmount().toPlainString(),
                entry.getCurrencyCode(),
                entry.getIncomeDate(),
                entry.isRecurring()
        );
    }

    private RecurringIncomeResponse toRecurringResponse(RecurringIncome schedule) {
        return new RecurringIncomeResponse(
                schedule.getId(),
                schedule.getSource().name(),
                sourceName(schedule.getSource()),
                schedule.getDescription(),
                schedule.getAmount().toPlainString(),
                schedule.getCurrencyCode(),
                schedule.getStartDate(),
                schedule.getEndDate(),
                schedule.isActive()
        );
    }

    private String sourceName(IncomeSource source) {
        return switch (source) {
            case SALARY -> "Salary";
            case FREELANCING -> "Freelancing";
            case BUSINESS -> "Business";
            case RENTAL -> "Rental";
            case INTEREST -> "Interest";
        };
    }
}

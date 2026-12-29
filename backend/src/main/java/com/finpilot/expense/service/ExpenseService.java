package com.finpilot.expense.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.expense.dto.*;
import com.finpilot.expense.entity.*;
import com.finpilot.expense.model.ExpenseCategory;
import com.finpilot.expense.repository.*;
import com.finpilot.onboarding.entity.FinancialProfile;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ExpenseService {
    private static final int MAX_HISTORY_MONTHS = 12;
    private static final int MAX_HISTORY_ITEMS = 200;
    private static final int MAX_SCHEDULES = 200;

    private final ExpenseEntryRepository expenseRepository;
    private final RecurringExpenseRepository recurringRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final UserAccountRepository userRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public ExpenseService(ExpenseEntryRepository expenseRepository,
                          RecurringExpenseRepository recurringRepository,
                          ExpenseCategoryRepository categoryRepository,
                          UserAccountRepository userRepository,
                          FinancialProfileRepository financialProfileRepository) {
        this.expenseRepository = expenseRepository;
        this.recurringRepository = recurringRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getCategories() {
        return categoryRepository.findAll().stream()
                .sorted(Comparator.comparing(ExpenseCategoryEntity::getId))
                .map(category -> new ExpenseCategoryResponse(category.getId(), category.getDisplayName()))
                .toList();
    }

    @Transactional
    public ExpenseOverviewResponse getOverview(UUID userId, YearMonth selectedMonth) {
        YearMonth current = YearMonth.now();
        if (selectedMonth.isAfter(current)) throw new InvalidRequestException("Expense reports cannot be requested for a future month");
        if (selectedMonth.isBefore(current.minusYears(10))) throw new InvalidRequestException("Expense reports are limited to the last 10 years");

        YearMonth first = selectedMonth.minusMonths(11);
        LocalDate from = first.atDay(1);
        LocalDate to = selectedMonth.atEndOfMonth();
        materializeRecurring(userId, from, to);
        List<ExpenseEntry> entries = expenseRepository.findForReport(userId, from, to);
        FinancialProfile profile = getProfile(userId);

        Map<YearMonth, BigDecimal> monthly = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) monthly.put(first.plusMonths(i), BigDecimal.ZERO);
        Map<ExpenseCategory, BigDecimal> categories = new EnumMap<>(ExpenseCategory.class);
        for (ExpenseCategory category : ExpenseCategory.values()) categories.put(category, BigDecimal.ZERO);
        BigDecimal selectedTotal = BigDecimal.ZERO;
        for (ExpenseEntry entry : entries) {
            YearMonth month = YearMonth.from(entry.getExpenseDate());
            monthly.computeIfPresent(month, (key, value) -> value.add(entry.getAmount()));
            categories.compute(entry.getCategory(), (key, value) -> value.add(entry.getAmount()));
            if (month.equals(selectedMonth)) selectedTotal = selectedTotal.add(entry.getAmount());
        }

        List<ExpenseRecordResponse> recent = entries.stream()
                .sorted(Comparator.comparing(ExpenseEntry::getExpenseDate).reversed())
                .limit(10)
                .map(this::toRecord)
                .toList();
        List<RecurringExpenseResponse> schedules = recurringRepository
                .findByUser_IdOrderByStartDateDescCreatedAtDesc(userId, PageRequest.of(0, MAX_SCHEDULES))
                .stream().map(this::toRecurring).toList();

        return new ExpenseOverviewResponse(
                selectedMonth.toString(),
                profile.getCurrencyCode(),
                selectedTotal.toPlainString(),
                categories.entrySet().stream().map(entry ->
                        new CategoryExpenseTotal(entry.getKey().name(), categoryName(entry.getKey()), entry.getValue().toPlainString())).toList(),
                monthly.entrySet().stream().map(entry ->
                        new MonthlyExpenseTotal(entry.getKey().toString(), entry.getValue().toPlainString())).toList(),
                recent,
                schedules);
    }

    @Transactional
    public List<ExpenseRecordResponse> getHistory(UUID userId, YearMonth fromMonth, YearMonth toMonth) {
        if (fromMonth.isAfter(toMonth)) throw new InvalidRequestException("History start month must not be after end month");
        if (fromMonth.until(toMonth, ChronoUnit.MONTHS) >= MAX_HISTORY_MONTHS) throw new InvalidRequestException("Expense history can be requested for up to 12 months at a time");
        if (toMonth.isAfter(YearMonth.now())) throw new InvalidRequestException("Expense history cannot be requested for a future month");
        materializeRecurring(userId, fromMonth.atDay(1), toMonth.atEndOfMonth());
        return expenseRepository.findByUser_IdAndExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(
                        userId, fromMonth.atDay(1), toMonth.atEndOfMonth(), PageRequest.of(0, MAX_HISTORY_ITEMS))
                .stream().map(this::toRecord).toList();
    }

    @Transactional
    public ExpenseRecordResponse createExpense(UUID userId, ExpenseRequest request) {
        if (request.expenseDate().isAfter(LocalDate.now())) throw new InvalidRequestException("Expense date cannot be in the future");
        UserAccount user = getUser(userId);
        requireCategory(request.category());
        ExpenseEntry entry = new ExpenseEntry(user, request.category(), request.description().trim(),
                request.amount(), getProfile(userId).getCurrencyCode(), request.expenseDate());
        return toRecord(expenseRepository.save(entry));
    }

    @Transactional
    public ExpenseRecordResponse updateExpense(UUID userId, UUID expenseId, ExpenseRequest request) {
        if (request.expenseDate().isAfter(LocalDate.now())) throw new InvalidRequestException("Expense date cannot be in the future");
        ExpenseEntry entry = expenseRepository.findByIdAndUser_IdAndRecurringScheduleIsNull(expenseId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        requireCategory(request.category());
        entry.update(request.category(), request.description().trim(), request.amount(),
                getProfile(userId).getCurrencyCode(), request.expenseDate());
        return toRecord(entry);
    }

    @Transactional
    public void deleteExpense(UUID userId, UUID expenseId) {
        ExpenseEntry entry = expenseRepository.findByIdAndUser_IdAndRecurringScheduleIsNull(expenseId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        expenseRepository.delete(entry);
    }

    @Transactional
    public RecurringExpenseResponse createRecurring(UUID userId, RecurringExpenseRequest request) {
        if (request.endDate() != null && request.endDate().isBefore(request.startDate()))
            throw new InvalidRequestException("Recurring expense end date must not be before start date");
        requireCategory(request.category());
        RecurringExpense schedule = new RecurringExpense(getUser(userId), request.category(),
                request.description().trim(), request.amount(), getProfile(userId).getCurrencyCode(),
                request.startDate(), request.endDate());
        schedule = recurringRepository.saveAndFlush(schedule);
        materializeSchedule(schedule, request.startDate(), LocalDate.now());
        return toRecurring(schedule);
    }

    @Transactional
    public RecurringExpenseResponse updateRecurring(UUID userId, UUID scheduleId, RecurringExpenseRequest request) {
        RecurringExpense schedule = recurringRepository.findByIdAndUser_Id(scheduleId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        if (!schedule.isActive()) throw new InvalidRequestException("An inactive recurring expense schedule cannot be edited");
        if (request.endDate() != null && request.endDate().isBefore(request.startDate()))
            throw new InvalidRequestException("Recurring expense end date must not be before start date");
        requireCategory(request.category());
        schedule.update(request.category(), request.description().trim(), request.amount(),
                getProfile(userId).getCurrencyCode(), request.startDate(), request.endDate());
        materializeSchedule(schedule, request.startDate(), LocalDate.now());
        return toRecurring(schedule);
    }

    @Transactional
    public void deleteRecurring(UUID userId, UUID scheduleId) {
        RecurringExpense schedule = recurringRepository.findByIdAndUser_Id(scheduleId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        if (schedule.isActive()) {
            materializeSchedule(schedule, schedule.getStartDate(), LocalDate.now());
            schedule.deactivate(LocalDate.now());
        }
    }

    private void materializeRecurring(UUID userId, LocalDate from, LocalDate to) {
        LocalDate through = to.isAfter(LocalDate.now()) ? LocalDate.now() : to;
        if (from.isAfter(through)) return;
        for (RecurringExpense schedule : recurringRepository.findOverlappingRange(userId, from, through))
            materializeSchedule(schedule, from, through);
    }

    private void materializeSchedule(RecurringExpense schedule, LocalDate from, LocalDate to) {
        LocalDate through = to.isAfter(LocalDate.now()) ? LocalDate.now() : to;
        LocalDate effectiveStart = from.isAfter(schedule.getStartDate()) ? from : schedule.getStartDate();
        if (schedule.getEndDate() != null && schedule.getEndDate().isBefore(through)) through = schedule.getEndDate();
        if (effectiveStart.isAfter(through)) return;
        int day = schedule.getStartDate().getDayOfMonth();
        YearMonth month = YearMonth.from(effectiveStart);
        YearMonth last = YearMonth.from(through);
        while (!month.isAfter(last)) {
            LocalDate occurrence = month.atDay(Math.min(day, month.lengthOfMonth()));
            if (!occurrence.isBefore(schedule.getStartDate()) && !occurrence.isBefore(effectiveStart)
                    && !occurrence.isAfter(through)
                    && (schedule.getEndDate() == null || !occurrence.isAfter(schedule.getEndDate()))) {
                expenseRepository.insertRecurringOccurrence(UUID.randomUUID(), schedule.getUserId(), schedule.getId(),
                        schedule.getCategory().name(), schedule.getDescription(), schedule.getAmount(),
                        schedule.getCurrencyCode(), occurrence);
            }
            month = month.plusMonths(1);
        }
    }

    private void requireCategory(ExpenseCategory category) {
        if (!categoryRepository.existsById(category.name()))
            throw new InvalidRequestException("Expense category is not supported");
    }

    private UserAccount getUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
    }

    private FinancialProfile getProfile(UUID userId) {
        return financialProfileRepository.findById(userId)
                .orElseThrow(() -> new InvalidRequestException("Complete your financial profile before adding expenses"));
    }

    private ExpenseRecordResponse toRecord(ExpenseEntry entry) {
        return new ExpenseRecordResponse(entry.getId(), entry.getCategory().name(), categoryName(entry.getCategory()),
                entry.getDescription(), entry.getAmount().toPlainString(), entry.getCurrencyCode(),
                entry.getExpenseDate(), entry.isRecurring());
    }

    private RecurringExpenseResponse toRecurring(RecurringExpense schedule) {
        return new RecurringExpenseResponse(schedule.getId(), schedule.getCategory().name(), categoryName(schedule.getCategory()),
                schedule.getDescription(), schedule.getAmount().toPlainString(), schedule.getCurrencyCode(),
                schedule.getStartDate(), schedule.getEndDate(), schedule.isActive());
    }

    private String categoryName(ExpenseCategory category) {
        return switch (category) {
            case HOUSING -> "Housing";
            case FOOD -> "Food & dining";
            case TRANSPORT -> "Transport";
            case UTILITIES -> "Utilities";
            case HEALTH -> "Health";
            case EDUCATION -> "Education";
            case ENTERTAINMENT -> "Entertainment";
            case SHOPPING -> "Shopping";
            case TRAVEL -> "Travel";
            case OTHER -> "Other";
        };
    }
}

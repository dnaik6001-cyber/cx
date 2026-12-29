package com.finpilot.budget.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.budget.dto.*;
import com.finpilot.budget.entity.*;
import com.finpilot.budget.model.BudgetStatus;
import com.finpilot.budget.repository.*;
import com.finpilot.expense.model.ExpenseCategory;
import com.finpilot.expense.repository.ExpenseEntryRepository;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class BudgetService {
    private final BudgetRepository budgetRepository;
    private final BudgetCategoryRepository categoryRepository;
    private final BudgetAlertRepository alertRepository;
    private final ExpenseEntryRepository expenseRepository;
    private final UserAccountRepository userRepository;
    private final FinancialProfileRepository profileRepository;

    public BudgetService(BudgetRepository budgetRepository,
                         BudgetCategoryRepository categoryRepository,
                         BudgetAlertRepository alertRepository,
                         ExpenseEntryRepository expenseRepository,
                         UserAccountRepository userRepository,
                         FinancialProfileRepository profileRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.alertRepository = alertRepository;
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public BudgetOverviewResponse saveBudget(UUID userId, BudgetRequest request) {
        if (request.categories().size() > ExpenseCategory.values().length) {
            throw new InvalidRequestException("Too many budget categories");
        }
        Set<ExpenseCategory> categories = new HashSet<>();
        for (CategoryLimitRequest category : request.categories()) {
            if (!categories.add(category.category())) {
                throw new InvalidRequestException("A category can only appear once in a budget");
            }
        }
        UserAccount user = userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
        String currency = profileRepository.findById(userId)
                .orElseThrow(() -> new InvalidRequestException("Complete your financial profile before creating a budget"))
                .getCurrencyCode();
        BigDecimal threshold = request.alertThreshold() == null ? new BigDecimal("80.00") : request.alertThreshold();
        LocalDate month = request.month().atDay(1);

        Budget budget = budgetRepository.findByUser_IdAndMonth(userId, month).orElse(null);
        if (budget == null) {
            budget = new Budget(user, month, request.totalLimit(), currency,
                    request.rolloverEnabled(), threshold);
            budget = budgetRepository.saveAndFlush(budget);
        } else {
            budget.update(month, request.totalLimit(), currency, request.rolloverEnabled(), threshold);
        }

        Set<UUID> kept = new HashSet<>();
        for (CategoryLimitRequest item : request.categories()) {
            BudgetCategory existing = categoryRepository
                    .findByBudget_IdAndCategory(budget.getId(), item.category()).orElse(null);
            if (existing == null) {
                existing = new BudgetCategory(budget, item.category(), item.limit());
                existing = categoryRepository.save(existing);
            } else {
                existing.updateLimit(item.limit());
            }
            kept.add(existing.getId());
        }
        for (BudgetCategory existing : categoryRepository.findByBudget_Id(budget.getId())) {
            if (!kept.contains(existing.getId())) {
                categoryRepository.delete(existing);
            }
        }
        return getOverview(userId, request.month());
    }

    @Transactional
    public BudgetOverviewResponse getOverview(UUID userId, YearMonth month) {
        LocalDate monthStart = month.atDay(1);
        Budget budget = budgetRepository.findByUser_IdAndMonth(userId, monthStart)
                .orElseThrow(() -> new InvalidRequestException("No budget exists for this month"));

        BigDecimal spent = safe(expenseRepository.sumAmountByUserAndDate(
                userId, monthStart, month.atEndOfMonth()));
        BigDecimal remaining = budget.getTotalLimit().subtract(spent);
        BigDecimal percent = percentUsed(spent, budget.getTotalLimit());
        BudgetStatus status = spent.compareTo(budget.getTotalLimit()) > 0
                ? BudgetStatus.EXCEEDED
                : percent.compareTo(budget.getAlertThreshold()) >= 0
                    ? BudgetStatus.WARNING
                    : BudgetStatus.ON_TRACK;

        List<CategoryProgressResponse> categoryProgress = new ArrayList<>();
        for (BudgetCategory category : categoryRepository.findByBudget_Id(budget.getId())) {
            applyRollover(userId, month, budget, category);
            BigDecimal categorySpent = safe(expenseRepository.sumAmountByUserCategoryAndDate(
                    userId, category.getCategory().name(), monthStart, month.atEndOfMonth()));
            BigDecimal effectiveLimit = category.getLimitAmount().add(category.getRolloverAmount());
            BigDecimal categoryRemaining = effectiveLimit.subtract(categorySpent);
            BigDecimal categoryPercent = percentUsed(categorySpent, effectiveLimit);
            BudgetStatus categoryStatus = categorySpent.compareTo(effectiveLimit) > 0
                    ? BudgetStatus.EXCEEDED
                    : categoryPercent.compareTo(budget.getAlertThreshold()) >= 0
                        ? BudgetStatus.WARNING
                        : BudgetStatus.ON_TRACK;
            categoryProgress.add(new CategoryProgressResponse(
                    category.getCategory().name(),
                    categoryName(category.getCategory()),
                    category.getLimitAmount().toPlainString(),
                    category.getRolloverAmount().toPlainString(),
                    effectiveLimit.toPlainString(),
                    categorySpent.toPlainString(),
                    categoryRemaining.toPlainString(),
                    categoryPercent.toPlainString(),
                    categoryStatus.name()));
        }

        generateAlerts(userId, budget, spent, percent, categoryProgress);
        List<BudgetAlertResponse> alerts = alertRepository
                .findByUser_IdAndBudget_IdAndAcknowledgedFalseOrderByCreatedAtDesc(userId, budget.getId())
                .stream()
                .map(alert -> new BudgetAlertResponse(
                        alert.getId(),
                        alert.getCategory() == null ? null : alert.getCategory().name(),
                        alert.getAlertType(),
                        alert.getThresholdPercent().toPlainString(),
                        alert.getSpentPercent().toPlainString(),
                        alert.isAcknowledged()))
                .toList();

        return new BudgetOverviewResponse(
                month.toString(),
                budget.getCurrencyCode(),
                budget.getTotalLimit().toPlainString(),
                spent.toPlainString(),
                remaining.toPlainString(),
                percent.toPlainString(),
                status.name(),
                budget.isRolloverEnabled(),
                budget.getAlertThreshold().toPlainString(),
                categoryProgress,
                alerts);
    }

    @Transactional
    public void acknowledgeAlert(UUID userId, UUID alertId) {
        BudgetAlert alert = alertRepository.findByIdAndUser_Id(alertId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        alert.acknowledge();
    }

    @Transactional
    public void deleteBudget(UUID userId, YearMonth month) {
        Budget budget = budgetRepository.findByUser_IdAndMonth(userId, month.atDay(1))
                .orElseThrow(ResourceNotFoundException::new);
        budgetRepository.delete(budget);
    }

    private void applyRollover(UUID userId, YearMonth month, Budget budget, BudgetCategory category) {
        if (!budget.isRolloverEnabled()) {
            category.setRolloverAmount(BigDecimal.ZERO);
            return;
        }
        YearMonth previousMonth = month.minusMonths(1);
        Optional<Budget> previous = budgetRepository.findByUser_IdAndMonth(
                userId, previousMonth.atDay(1));
        if (previous.isEmpty()) {
            category.setRolloverAmount(BigDecimal.ZERO);
            return;
        }
        Optional<BudgetCategory> previousCategory = categoryRepository
                .findByBudget_IdAndCategory(previous.get().getId(), category.getCategory());
        if (previousCategory.isEmpty()) {
            category.setRolloverAmount(BigDecimal.ZERO);
            return;
        }
        BigDecimal previousLimit = previousCategory.get().getLimitAmount();
        BigDecimal previousSpent = safe(expenseRepository.sumAmountByUserCategoryAndDate(
                userId, category.getCategory().name(),
                previousMonth.atDay(1), previousMonth.atEndOfMonth()));
        category.setRolloverAmount(previousLimit.subtract(previousSpent).max(BigDecimal.ZERO));
    }

    private void generateAlerts(UUID userId, Budget budget, BigDecimal spent, BigDecimal percent,
                                List<CategoryProgressResponse> categories) {
        if (percent.compareTo(budget.getAlertThreshold()) >= 0) {
            createAlertIfMissing(userId, budget, null, "OVERALL", budget.getAlertThreshold(), percent);
        }
        for (CategoryProgressResponse category : categories) {
            BigDecimal categoryPercent = new BigDecimal(category.percentUsed());
            if (categoryPercent.compareTo(budget.getAlertThreshold()) >= 0) {
                createAlertIfMissing(userId, budget, ExpenseCategory.valueOf(category.category()),
                        "CATEGORY", budget.getAlertThreshold(), categoryPercent);
            }
        }
    }

    private void createAlertIfMissing(UUID userId, Budget budget, ExpenseCategory category,
                                      String type, BigDecimal threshold, BigDecimal spentPercent) {
        for (BudgetAlert alert : alertRepository
                .findByUser_IdAndBudget_IdAndAcknowledgedFalseOrderByCreatedAtDesc(userId, budget.getId())) {
            if (alert.getAlertType().equals(type)
                    && Objects.equals(alert.getCategory(), category)) return;
        }
        UserAccount user = userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
        alertRepository.save(new BudgetAlert(user, budget, category, type, threshold,
                spentPercent.setScale(2, RoundingMode.HALF_UP)));
    }

    private BigDecimal percentUsed(BigDecimal spent, BigDecimal limit) {
        if (limit.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return spent.multiply(new BigDecimal("100"))
                .divide(limit, 2, RoundingMode.HALF_UP);
    }
    private BigDecimal safe(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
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

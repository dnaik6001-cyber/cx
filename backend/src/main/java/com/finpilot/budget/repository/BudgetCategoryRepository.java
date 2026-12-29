package com.finpilot.budget.repository;

import com.finpilot.budget.entity.BudgetCategory;
import com.finpilot.expense.model.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetCategoryRepository extends JpaRepository<BudgetCategory, UUID> {
    List<BudgetCategory> findByBudget_Id(UUID budgetId);
    Optional<BudgetCategory> findByBudget_IdAndCategory(UUID budgetId, ExpenseCategory category);
    void deleteByBudget_Id(UUID budgetId);
}

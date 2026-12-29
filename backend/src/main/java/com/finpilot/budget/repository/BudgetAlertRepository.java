package com.finpilot.budget.repository;

import com.finpilot.budget.entity.BudgetAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface BudgetAlertRepository extends JpaRepository<BudgetAlert, UUID> {
    List<BudgetAlert> findByUser_IdAndBudget_IdAndAcknowledgedFalseOrderByCreatedAtDesc(
            UUID userId, UUID budgetId);
    Optional<BudgetAlert> findByIdAndUser_Id(UUID id, UUID userId);
}

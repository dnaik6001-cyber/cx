package com.finpilot.budget.repository;

import com.finpilot.budget.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface BudgetRepository extends JpaRepository<Budget, UUID> {
    Optional<Budget> findByUser_IdAndMonth(UUID userId, LocalDate month);
}

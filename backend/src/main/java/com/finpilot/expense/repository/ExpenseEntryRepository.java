package com.finpilot.expense.repository;

import com.finpilot.expense.entity.ExpenseEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.*;

public interface ExpenseEntryRepository extends JpaRepository<ExpenseEntry, UUID> {
    @Query(value = """
            select coalesce(sum(expense_amount.amount), 0)
            from finpilot.expense expense_amount
            where expense_amount.user_id = :userId
              and expense_amount.expense_date between :from and :to
            """, nativeQuery = true)
    java.math.BigDecimal sumAmountByUserAndDate(
            @Param("userId") UUID userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query(value = """
            select coalesce(sum(expense_amount.amount), 0)
            from finpilot.expense expense_amount
            where expense_amount.user_id = :userId
              and expense_amount.category_id = :category
              and expense_amount.expense_date between :from and :to
            """, nativeQuery = true)
    java.math.BigDecimal sumAmountByUserCategoryAndDate(
            @Param("userId") UUID userId,
            @Param("category") String category,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    Optional<ExpenseEntry> findByIdAndUser_IdAndRecurringScheduleIsNull(UUID id, UUID userId);

    List<ExpenseEntry> findByUser_IdAndExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(
            UUID userId, LocalDate from, LocalDate to, Pageable pageable);

    @Query("""
            select entry from ExpenseEntry entry
            where entry.user.id = :userId and entry.expenseDate between :from and :to
            order by entry.expenseDate asc
            """)
    List<ExpenseEntry> findForReport(
            @Param("userId") UUID userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Modifying
    @Query(value = """
            INSERT INTO finpilot.expense (
                id, user_id, recurring_expense_id, category_id, description,
                amount, currency_code, expense_date, created_at, updated_at
            )
            VALUES (
                :id, :userId, :scheduleId, :category, :description,
                :amount, :currencyCode, :expenseDate, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            )
            ON CONFLICT (recurring_expense_id, expense_date)
                WHERE recurring_expense_id IS NOT NULL
            DO NOTHING
            """, nativeQuery = true)
    int insertRecurringOccurrence(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("scheduleId") UUID scheduleId,
            @Param("category") String category,
            @Param("description") String description,
            @Param("amount") java.math.BigDecimal amount,
            @Param("currencyCode") String currencyCode,
            @Param("expenseDate") LocalDate expenseDate);
}

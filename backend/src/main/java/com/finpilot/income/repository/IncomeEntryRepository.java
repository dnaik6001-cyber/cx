package com.finpilot.income.repository;

import com.finpilot.income.entity.IncomeEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IncomeEntryRepository extends JpaRepository<IncomeEntry, UUID> {

    Optional<IncomeEntry> findByIdAndUser_Id(UUID id, UUID userId);

    Optional<IncomeEntry> findByIdAndUser_IdAndRecurringScheduleIsNull(UUID id, UUID userId);

    List<IncomeEntry> findByUser_IdAndIncomeDateBetweenOrderByIncomeDateDescCreatedAtDesc(
            UUID userId,
            LocalDate from,
            LocalDate to,
            Pageable pageable
    );

    List<IncomeEntry> findByUser_IdAndIncomeDateBetweenOrderByIncomeDateDescCreatedAtDesc(
            UUID userId,
            LocalDate from,
            LocalDate to
    );

    @Query("""
            select entry from IncomeEntry entry
            where entry.user.id = :userId and entry.incomeDate between :from and :to
            order by entry.incomeDate asc
            """)
    List<IncomeEntry> findForReport(
            @Param("userId") UUID userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Modifying
    @Query(value = """
            INSERT INTO finpilot.income (
                id, user_id, recurring_income_id, source_id, description,
                amount, currency_code, income_date, created_at, updated_at
            )
            VALUES (
                :id, :userId, :scheduleId, :source, :description,
                :amount, :currencyCode, :incomeDate, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            )
            ON CONFLICT (recurring_income_id, income_date)
                WHERE recurring_income_id IS NOT NULL
            DO NOTHING
            """, nativeQuery = true)
    int insertRecurringOccurrence(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("scheduleId") UUID scheduleId,
            @Param("source") String source,
            @Param("description") String description,
            @Param("amount") java.math.BigDecimal amount,
            @Param("currencyCode") String currencyCode,
            @Param("incomeDate") LocalDate incomeDate
    );
}

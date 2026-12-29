package com.finpilot.expense.repository;

import com.finpilot.expense.entity.RecurringExpense;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.*;

public interface RecurringExpenseRepository extends JpaRepository<RecurringExpense, UUID> {
    Optional<RecurringExpense> findByIdAndUser_Id(UUID id, UUID userId);

    List<RecurringExpense> findByUser_IdOrderByStartDateDescCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("""
            select schedule from RecurringExpense schedule
            where schedule.user.id = :userId
              and schedule.active = true
              and schedule.startDate <= :through
              and (schedule.endDate is null or schedule.endDate >= :from)
            """)
    List<RecurringExpense> findOverlappingRange(
            @Param("userId") UUID userId,
            @Param("from") LocalDate from,
            @Param("through") LocalDate through);
}

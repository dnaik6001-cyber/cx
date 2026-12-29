package com.finpilot.income.repository;

import com.finpilot.income.entity.RecurringIncome;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecurringIncomeRepository extends JpaRepository<RecurringIncome, UUID> {

    Optional<RecurringIncome> findByIdAndUser_Id(UUID id, UUID userId);

    List<RecurringIncome> findByUser_IdOrderByStartDateDescCreatedAtDesc(UUID userId, Pageable pageable);

    List<RecurringIncome> findByUser_IdOrderByStartDateDescCreatedAtDesc(UUID userId);

    @Query("""
            select schedule from RecurringIncome schedule
            where schedule.user.id = :userId
              and schedule.startDate <= :to
              and (schedule.endDate is null or schedule.endDate >= :from)
            """)
    List<RecurringIncome> findOverlappingRange(
            @Param("userId") UUID userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );
}

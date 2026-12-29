package com.finpilot.income.repository;

import com.finpilot.income.entity.IncomeSourceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncomeSourceRepository extends JpaRepository<IncomeSourceEntity, String> {
}

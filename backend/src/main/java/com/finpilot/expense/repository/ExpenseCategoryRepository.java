package com.finpilot.expense.repository;

import com.finpilot.expense.entity.ExpenseCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategoryEntity, String> {}

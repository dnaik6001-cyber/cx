package com.finpilot.onboarding.repository;

import com.finpilot.onboarding.entity.FinancialPreferences;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FinancialPreferencesRepository extends JpaRepository<FinancialPreferences, UUID> {
}

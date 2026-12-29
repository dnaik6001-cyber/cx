package com.finpilot.onboarding.repository;

import com.finpilot.onboarding.entity.FinancialProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FinancialProfileRepository extends JpaRepository<FinancialProfile, UUID> {
}

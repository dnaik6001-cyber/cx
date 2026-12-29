package com.finpilot.onboarding.repository;

import com.finpilot.onboarding.entity.RiskProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RiskProfileRepository extends JpaRepository<RiskProfile, UUID> {
}

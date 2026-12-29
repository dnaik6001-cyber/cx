package com.finpilot.onboarding.repository;

import com.finpilot.onboarding.entity.EmploymentDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EmploymentDetailsRepository extends JpaRepository<EmploymentDetails, UUID> {
}

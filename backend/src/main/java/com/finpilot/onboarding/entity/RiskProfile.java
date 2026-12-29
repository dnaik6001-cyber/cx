package com.finpilot.onboarding.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.onboarding.model.ExperienceCategory;
import com.finpilot.onboarding.model.ExperienceLevel;
import com.finpilot.onboarding.model.RiskCategory;
import com.finpilot.onboarding.model.RiskTolerance;
import com.finpilot.onboarding.service.ScoringResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "risk_profiles", schema = "finpilot")
public class RiskProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", nullable = false, length = 20)
    private ExperienceLevel experienceLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_tolerance", nullable = false, length = 20)
    private RiskTolerance riskTolerance;

    @Column(name = "experience_score", nullable = false)
    private int experienceScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_category", nullable = false, length = 20)
    private ExperienceCategory experienceCategory;

    @Column(name = "tolerance_score", nullable = false)
    private int toleranceScore;

    @Column(name = "employment_stability_score", nullable = false)
    private int employmentStabilityScore;

    @Column(name = "dependents_score", nullable = false)
    private int dependentsScore;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_category", nullable = false, length = 20)
    private RiskCategory riskCategory;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RiskProfile() {
    }

    public RiskProfile(UserAccount user) {
        this.user = user;
    }

    @PrePersist
    void setCreatedAt() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void setUpdatedAt() {
        updatedAt = Instant.now();
    }

    public void update(
            ExperienceLevel experienceLevel,
            RiskTolerance riskTolerance,
            ScoringResult scoring
    ) {
        this.experienceLevel = experienceLevel;
        this.riskTolerance = riskTolerance;
        this.experienceScore = scoring.experienceScore();
        this.experienceCategory = scoring.experienceCategory();
        this.toleranceScore = scoring.toleranceScore();
        this.employmentStabilityScore = scoring.employmentStabilityScore();
        this.dependentsScore = scoring.dependentsScore();
        this.riskScore = scoring.riskScore();
        this.riskCategory = scoring.riskCategory();
    }

    public UserAccount getUser() {
        return user;
    }

    public ExperienceLevel getExperienceLevel() {
        return experienceLevel;
    }

    public RiskTolerance getRiskTolerance() {
        return riskTolerance;
    }

    public int getExperienceScore() {
        return experienceScore;
    }

    public ExperienceCategory getExperienceCategory() {
        return experienceCategory;
    }

    public int getToleranceScore() {
        return toleranceScore;
    }

    public int getEmploymentStabilityScore() {
        return employmentStabilityScore;
    }

    public int getDependentsScore() {
        return dependentsScore;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public RiskCategory getRiskCategory() {
        return riskCategory;
    }
}

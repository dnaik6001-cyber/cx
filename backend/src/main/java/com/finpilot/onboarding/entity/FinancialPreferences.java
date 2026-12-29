package com.finpilot.onboarding.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.onboarding.model.FinancialGoal;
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
@Table(name = "financial_preferences", schema = "finpilot")
public class FinancialPreferences {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_goal", nullable = false, length = 30)
    private FinancialGoal primaryGoal;

    @Column(name = "monthly_summary_enabled", nullable = false)
    private boolean monthlySummaryEnabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FinancialPreferences() {
    }

    public FinancialPreferences(UserAccount user) {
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

    public void update(FinancialGoal primaryGoal, boolean monthlySummaryEnabled) {
        this.primaryGoal = primaryGoal;
        this.monthlySummaryEnabled = monthlySummaryEnabled;
    }

    public UserAccount getUser() {
        return user;
    }

    public FinancialGoal getPrimaryGoal() {
        return primaryGoal;
    }

    public boolean isMonthlySummaryEnabled() {
        return monthlySummaryEnabled;
    }
}

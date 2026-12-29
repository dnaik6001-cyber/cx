package com.finpilot.onboarding.entity;

import com.finpilot.auth.entity.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "financial_profiles", schema = "finpilot")
public class FinancialProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserAccount user;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(name = "monthly_income", nullable = false, precision = 19, scale = 2)
    private BigDecimal monthlyIncome;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "dependents_count", nullable = false)
    private int dependentsCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FinancialProfile() {
    }

    public FinancialProfile(UserAccount user) {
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
            String countryCode,
            BigDecimal monthlyIncome,
            String currencyCode,
            int dependentsCount
    ) {
        this.countryCode = countryCode;
        this.monthlyIncome = monthlyIncome;
        this.currencyCode = currencyCode;
        this.dependentsCount = dependentsCount;
    }

    public UserAccount getUser() {
        return user;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public BigDecimal getMonthlyIncome() {
        return monthlyIncome;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public int getDependentsCount() {
        return dependentsCount;
    }
}

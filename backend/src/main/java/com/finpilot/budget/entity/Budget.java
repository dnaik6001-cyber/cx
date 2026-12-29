package com.finpilot.budget.entity;

import com.finpilot.auth.entity.UserAccount;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "budgets", schema = "finpilot")
public class Budget {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;
    @Column(name = "budget_month", nullable = false) private LocalDate month;
    @Column(name = "total_limit", nullable = false, precision = 19, scale = 2) private BigDecimal totalLimit;
    @Column(name = "currency_code", nullable = false, length = 3) private String currencyCode;
    @Column(name = "rollover_enabled", nullable = false) private boolean rolloverEnabled;
    @Column(name = "alert_threshold", nullable = false, precision = 5, scale = 2) private BigDecimal alertThreshold;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Budget() {}
    public Budget(UserAccount user, LocalDate month, BigDecimal totalLimit, String currencyCode,
                  boolean rolloverEnabled, BigDecimal alertThreshold) {
        update(month, totalLimit, currencyCode, rolloverEnabled, alertThreshold);
        this.user = user;
    }
    @PrePersist void setCreatedAt() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void setUpdatedAt() { updatedAt = Instant.now(); }
    public void update(LocalDate month, BigDecimal totalLimit, String currencyCode,
                       boolean rolloverEnabled, BigDecimal alertThreshold) {
        this.month = month; this.totalLimit = totalLimit; this.currencyCode = currencyCode;
        this.rolloverEnabled = rolloverEnabled; this.alertThreshold = alertThreshold;
    }
    public UUID getId() { return id; }
    public UUID getUserId() { return user.getId(); }
    public LocalDate getMonth() { return month; }
    public BigDecimal getTotalLimit() { return totalLimit; }
    public String getCurrencyCode() { return currencyCode; }
    public boolean isRolloverEnabled() { return rolloverEnabled; }
    public BigDecimal getAlertThreshold() { return alertThreshold; }
}

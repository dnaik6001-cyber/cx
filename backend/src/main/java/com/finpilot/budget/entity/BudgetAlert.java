package com.finpilot.budget.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.expense.model.ExpenseCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "budget_alerts", schema = "finpilot")
public class BudgetAlert {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    private Budget budget;
    @Enumerated(EnumType.STRING)
    @Column(name = "category_id")
    private ExpenseCategory category;
    @Column(name = "alert_type", nullable = false, length = 20) private String alertType;
    @Column(name = "threshold_percent", nullable = false, precision = 5, scale = 2) private BigDecimal thresholdPercent;
    @Column(name = "spent_percent", nullable = false, precision = 5, scale = 2) private BigDecimal spentPercent;
    @Column(nullable = false) private boolean acknowledged;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected BudgetAlert() {}
    public BudgetAlert(UserAccount user, Budget budget, ExpenseCategory category, String alertType,
                       BigDecimal thresholdPercent, BigDecimal spentPercent) {
        this.user = user; this.budget = budget; this.category = category; this.alertType = alertType;
        this.thresholdPercent = thresholdPercent; this.spentPercent = spentPercent;
        this.acknowledged = false;
    }
    @PrePersist void setCreatedAt() { createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getUserId() { return user.getId(); }
    public ExpenseCategory getCategory() { return category; }
    public String getAlertType() { return alertType; }
    public BigDecimal getThresholdPercent() { return thresholdPercent; }
    public BigDecimal getSpentPercent() { return spentPercent; }
    public boolean isAcknowledged() { return acknowledged; }
    public void acknowledge() { acknowledged = true; }
}

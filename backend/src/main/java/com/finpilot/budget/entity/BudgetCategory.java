package com.finpilot.budget.entity;

import com.finpilot.expense.model.ExpenseCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "budget_categories", schema = "finpilot")
public class BudgetCategory {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    private Budget budget;
    @Enumerated(EnumType.STRING)
    @Column(name = "category_id", nullable = false, length = 30)
    private ExpenseCategory category;
    @Column(name = "limit_amount", nullable = false, precision = 19, scale = 2) private BigDecimal limitAmount;
    @Column(name = "rollover_amount", nullable = false, precision = 19, scale = 2) private BigDecimal rolloverAmount;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected BudgetCategory() {}
    public BudgetCategory(Budget budget, ExpenseCategory category, BigDecimal limitAmount) {
        this.budget = budget; this.category = category; this.limitAmount = limitAmount;
        this.rolloverAmount = BigDecimal.ZERO;
    }
    @PrePersist void setCreatedAt() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void setUpdatedAt() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public ExpenseCategory getCategory() { return category; }
    public BigDecimal getLimitAmount() { return limitAmount; }
    public BigDecimal getRolloverAmount() { return rolloverAmount; }
    public void setRolloverAmount(BigDecimal rolloverAmount) { this.rolloverAmount = rolloverAmount; }
    public void updateLimit(BigDecimal limitAmount) { this.limitAmount = limitAmount; }
}

package com.finpilot.expense.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.expense.model.ExpenseCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "recurring_expense", schema = "finpilot")
public class RecurringExpense {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(name = "category_id", nullable = false, length = 30)
    private ExpenseCategory category;

    @Column(nullable = false, length = 120)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RecurringExpense() {
    }

    public RecurringExpense(UserAccount user, ExpenseCategory category, String description,
                            BigDecimal amount, String currencyCode, LocalDate startDate, LocalDate endDate) {
        this.user = user;
        update(category, description, amount, currencyCode, startDate, endDate);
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

    public void update(ExpenseCategory category, String description, BigDecimal amount,
                       String currencyCode, LocalDate startDate, LocalDate endDate) {
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.currencyCode = currencyCode;
        this.startDate = startDate;
        this.endDate = endDate;
        this.active = true;
    }

    public void deactivate(LocalDate effectiveEndDate) {
        if (!effectiveEndDate.isBefore(startDate)
                && (endDate == null || effectiveEndDate.isBefore(endDate))) {
            endDate = effectiveEndDate;
        }
        active = false;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return user.getId(); }
    public UserAccount getUser() { return user; }
    public ExpenseCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public boolean isActive() { return active; }
}

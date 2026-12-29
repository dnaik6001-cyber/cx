package com.finpilot.expense.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.expense.model.ExpenseCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "expense", schema = "finpilot")
public class ExpenseEntry {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recurring_expense_id")
    private RecurringExpense recurringSchedule;

    @Enumerated(EnumType.STRING)
    @Column(name = "category_id", nullable = false, length = 30)
    private ExpenseCategory category;

    @Column(nullable = false, length = 120)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ExpenseEntry() {
    }

    public ExpenseEntry(UserAccount user, ExpenseCategory category, String description,
                        BigDecimal amount, String currencyCode, LocalDate expenseDate) {
        this.user = user;
        update(category, description, amount, currencyCode, expenseDate);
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
                       String currencyCode, LocalDate expenseDate) {
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.currencyCode = currencyCode;
        this.expenseDate = expenseDate;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return user.getId(); }
    public ExpenseCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public boolean isRecurring() { return recurringSchedule != null; }
}

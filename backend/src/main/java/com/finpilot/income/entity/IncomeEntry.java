package com.finpilot.income.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.income.model.IncomeSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "income", schema = "finpilot")
public class IncomeEntry {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recurring_income_id")
    private RecurringIncome recurringSchedule;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_id", nullable = false, length = 30)
    private IncomeSource source;

    @Column(nullable = false, length = 120)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "income_date", nullable = false)
    private LocalDate incomeDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IncomeEntry() {
    }

    public IncomeEntry(UserAccount user, IncomeSource source, String description, BigDecimal amount,
                       String currencyCode, LocalDate incomeDate) {
        this.user = user;
        update(source, description, amount, currencyCode, incomeDate);
    }

    public IncomeEntry(UserAccount user, RecurringIncome recurringSchedule, IncomeSource source,
                       String description, BigDecimal amount, String currencyCode, LocalDate incomeDate) {
        this.user = user;
        this.recurringSchedule = recurringSchedule;
        update(source, description, amount, currencyCode, incomeDate);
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

    public void update(IncomeSource source, String description, BigDecimal amount,
                       String currencyCode, LocalDate incomeDate) {
        this.source = source;
        this.description = description;
        this.amount = amount;
        this.currencyCode = currencyCode;
        this.incomeDate = incomeDate;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return user.getId();
    }

    public IncomeSource getSource() {
        return source;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public LocalDate getIncomeDate() {
        return incomeDate;
    }

    public boolean isRecurring() {
        return recurringSchedule != null;
    }
}

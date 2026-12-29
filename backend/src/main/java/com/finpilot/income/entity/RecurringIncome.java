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
@Table(name = "recurring_income", schema = "finpilot")
public class RecurringIncome {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_id", nullable = false, length = 30)
    private IncomeSource source;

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

    protected RecurringIncome() {
    }

    public RecurringIncome(UserAccount user, IncomeSource source, String description, BigDecimal amount,
                           String currencyCode, LocalDate startDate, LocalDate endDate) {
        this.user = user;
        update(source, description, amount, currencyCode, startDate, endDate);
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
                       String currencyCode, LocalDate startDate, LocalDate endDate) {
        this.source = source;
        this.description = description;
        this.amount = amount;
        this.currencyCode = currencyCode;
        this.startDate = startDate;
        this.endDate = endDate;
        this.active = true;
    }

    public void updateDetails(IncomeSource source, String description, BigDecimal amount,
                              String currencyCode, LocalDate startDate, LocalDate endDate) {
        this.source = source;
        this.description = description;
        this.amount = amount;
        this.currencyCode = currencyCode;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public void deactivate(LocalDate effectiveEndDate) {
        if (!effectiveEndDate.isBefore(startDate)
                && (endDate == null || effectiveEndDate.isBefore(endDate))) {
            endDate = effectiveEndDate;
        }
        active = false;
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

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public boolean isActive() {
        return active;
    }
}

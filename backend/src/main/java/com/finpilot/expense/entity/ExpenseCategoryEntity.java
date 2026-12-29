package com.finpilot.expense.entity;

import com.finpilot.expense.model.ExpenseCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "expense_categories", schema = "finpilot")
public class ExpenseCategoryEntity {
    @Id
    @Column(length = 30)
    private String id;

    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    protected ExpenseCategoryEntity() {
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }
}

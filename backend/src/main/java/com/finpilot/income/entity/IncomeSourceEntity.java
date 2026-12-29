package com.finpilot.income.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "income_sources", schema = "finpilot")
public class IncomeSourceEntity {

    @Id
    private String id;

    @Column(name = "display_name", nullable = false, unique = true, length = 50)
    private String displayName;

    protected IncomeSourceEntity() {
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }
}

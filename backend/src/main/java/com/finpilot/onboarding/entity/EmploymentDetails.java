package com.finpilot.onboarding.entity;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.onboarding.model.EmploymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "employment_details", schema = "finpilot")
public class EmploymentDetails {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_status", nullable = false, length = 30)
    private EmploymentStatus employmentStatus;

    @Column(length = 100)
    private String industry;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected EmploymentDetails() {
    }

    public EmploymentDetails(UserAccount user) {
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

    public void update(EmploymentStatus employmentStatus, String industry) {
        this.employmentStatus = employmentStatus;
        this.industry = industry;
    }

    public UserAccount getUser() {
        return user;
    }

    public EmploymentStatus getEmploymentStatus() {
        return employmentStatus;
    }

    public String getIndustry() {
        return industry;
    }
}

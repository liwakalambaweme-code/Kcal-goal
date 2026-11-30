package com.kcalgoal.profile;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Optional personal and fitness details. One row per user, created the first time it is needed. */
@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    private UUID userId;

    private LocalDate dateOfBirth;

    @Column(nullable = false)
    private boolean dobIsEstimate = false;

    @Enumerated(EnumType.STRING)
    private Sex sex;

    private BigDecimal heightCm;

    @Enumerated(EnumType.STRING)
    private ActivityLevel activityLevel;

    @Enumerated(EnumType.STRING)
    private TrainingLevel trainingLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HeightUnit heightUnit = HeightUnit.CM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WeightUnit weightUnit = WeightUnit.KG;

    @Column(nullable = false)
    private String timeZone = "Africa/Lusaka";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OnboardingStatus onboardingStatus = OnboardingStatus.NOT_STARTED;

    private Integer manualKcalTarget;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected UserProfile() {
        // for JPA
    }

    public UserProfile(UUID userId) {
        this.userId = userId;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public boolean isDobIsEstimate() { return dobIsEstimate; }
    public Sex getSex() { return sex; }
    public BigDecimal getHeightCm() { return heightCm; }
    public ActivityLevel getActivityLevel() { return activityLevel; }
    public TrainingLevel getTrainingLevel() { return trainingLevel; }
    public HeightUnit getHeightUnit() { return heightUnit; }
    public WeightUnit getWeightUnit() { return weightUnit; }
    public String getTimeZone() { return timeZone; }
    public OnboardingStatus getOnboardingStatus() { return onboardingStatus; }
    public Integer getManualKcalTarget() { return manualKcalTarget; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setDateOfBirth(LocalDate dateOfBirth, boolean estimate) {
        this.dateOfBirth = dateOfBirth;
        this.dobIsEstimate = estimate;
    }
    public void setSex(Sex sex) { this.sex = sex; }
    public void setHeightCm(BigDecimal heightCm) { this.heightCm = heightCm; }
    public void setActivityLevel(ActivityLevel activityLevel) { this.activityLevel = activityLevel; }
    public void setTrainingLevel(TrainingLevel trainingLevel) { this.trainingLevel = trainingLevel; }
    public void setHeightUnit(HeightUnit heightUnit) { this.heightUnit = heightUnit; }
    public void setWeightUnit(WeightUnit weightUnit) { this.weightUnit = weightUnit; }
    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }
    public void setOnboardingStatus(OnboardingStatus onboardingStatus) { this.onboardingStatus = onboardingStatus; }
    public void setManualKcalTarget(Integer manualKcalTarget) { this.manualKcalTarget = manualKcalTarget; }
}
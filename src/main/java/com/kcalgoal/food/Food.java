package com.kcalgoal.food;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** A food or supplement with its nutrition per serving. ownerUserId is null for the shared catalogue. */
@Entity
@Table(name = "foods")
public class Food {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FoodKind kind = FoodKind.FOOD;

    @Column(nullable = false)
    private String servingLabel;

    private BigDecimal servingGrams;

    @Column(nullable = false)
    private BigDecimal kcal;

    @Column(name = "protein_g", nullable = false)
    private BigDecimal proteinG;

    @Column(name = "carbs_g", nullable = false)
    private BigDecimal carbsG;

    @Column(name = "fat_g", nullable = false)
    private BigDecimal fatG;

    private UUID ownerUserId;

    /** False for foods that should never be suggested as a meal (sugar, soft drink...). */
    @Column(nullable = false)
    private boolean recommendable = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Food() {
        // for JPA
    }

    public Food(UUID ownerUserId, String name, String brand, FoodKind kind, String servingLabel, BigDecimal servingGrams,
                BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {
        this.ownerUserId = ownerUserId;
        this.name = name;
        this.brand = brand;
        this.kind = kind;
        this.servingLabel = servingLabel;
        this.servingGrams = servingGrams;
        this.kcal = kcal;
        this.proteinG = proteinG;
        this.carbsG = carbsG;
        this.fatG = fatG;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public FoodKind getKind() { return kind; }
    public String getServingLabel() { return servingLabel; }
    public BigDecimal getServingGrams() { return servingGrams; }
    public BigDecimal getKcal() { return kcal; }
    public BigDecimal getProteinG() { return proteinG; }
    public BigDecimal getCarbsG() { return carbsG; }
    public BigDecimal getFatG() { return fatG; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isCustom() { return ownerUserId != null; }
    public boolean isRecommendable() { return recommendable; }
}
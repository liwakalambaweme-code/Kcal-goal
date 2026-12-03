package com.kcalgoal.diary;

import com.kcalgoal.food.Food;
import com.kcalgoal.food.FoodKind;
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
import java.time.LocalDate;
import java.util.UUID;

/**
 * One logged food. The food's name and its nutrition per serving are copied in, so the diary never changes
 * when a custom food is later deleted.
 */
@Entity
@Table(name = "diary_entries")
public class DiaryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate entryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType meal;

    private UUID foodId;

    @Column(nullable = false)
    private String foodName;

    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FoodKind kind;

    @Column(nullable = false)
    private String servingLabel;

    @Column(nullable = false)
    private BigDecimal servings;

    // nutrition for ONE serving
    @Column(nullable = false)
    private BigDecimal kcal;

    @Column(name = "protein_g", nullable = false)
    private BigDecimal proteinG;

    @Column(name = "carbs_g", nullable = false)
    private BigDecimal carbsG;

    @Column(name = "fat_g", nullable = false)
    private BigDecimal fatG;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected DiaryEntry() {
        // for JPA
    }

    public DiaryEntry(UUID userId, LocalDate entryDate, MealType meal, Food food, BigDecimal servings) {
        this.userId = userId;
        this.entryDate = entryDate;
        this.meal = meal;
        this.foodId = food.getId();
        this.foodName = food.getName();
        this.brand = food.getBrand();
        this.kind = food.getKind();
        this.servingLabel = food.getServingLabel();
        this.servings = servings;
        this.kcal = food.getKcal();
        this.proteinG = food.getProteinG();
        this.carbsG = food.getCarbsG();
        this.fatG = food.getFatG();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public LocalDate getEntryDate() { return entryDate; }
    public MealType getMeal() { return meal; }
    public UUID getFoodId() { return foodId; }
    public String getFoodName() { return foodName; }
    public String getBrand() { return brand; }
    public FoodKind getKind() { return kind; }
    public String getServingLabel() { return servingLabel; }
    public BigDecimal getServings() { return servings; }
    public BigDecimal getKcal() { return kcal; }
    public BigDecimal getProteinG() { return proteinG; }
    public BigDecimal getCarbsG() { return carbsG; }
    public BigDecimal getFatG() { return fatG; }
    public Instant getCreatedAt() { return createdAt; }

    public void change(MealType newMeal, BigDecimal newServings) {
        if (newMeal != null) this.meal = newMeal;
        if (newServings != null) this.servings = newServings;
    }
}
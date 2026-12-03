package com.kcalgoal.exercise;

import com.kcalgoal.goal.MuscleGroup;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One exercise. Catalogue exercises have no owner; custom ones belong to one person. */
@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleGroup muscleGroup;

    /** A finer label such as "Biceps" or "Upper chest". */
    private String focus;

    /** Comma separated MuscleGroup names, for example "SHOULDERS,ARMS". */
    private String secondaryGroups;

    private String equipment;
    private String description;

    /** One step per line. */
    private String instructions;

    private UUID ownerUserId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Exercise() {
        // for JPA
    }

    public Exercise(UUID ownerUserId, String name, MuscleGroup muscleGroup, String focus,
                    List<MuscleGroup> secondary, String equipment, String description) {
        this.ownerUserId = ownerUserId;
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.focus = focus;
        this.secondaryGroups = secondary == null || secondary.isEmpty() ? null
                : String.join(",", secondary.stream().map(Enum::name).toList());
        this.equipment = equipment;
        this.description = description;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public boolean isCustom() { return ownerUserId != null; }

    public List<MuscleGroup> secondaryList() {
        List<MuscleGroup> out = new ArrayList<>();
        if (secondaryGroups != null && !secondaryGroups.isBlank()) {
            for (String s : secondaryGroups.split(",")) {
                out.add(MuscleGroup.valueOf(s.trim()));
            }
        }
        return out;
    }

    public List<String> steps() {
        if (instructions == null || instructions.isBlank()) {
            return List.of();
        }
        return List.of(instructions.split("\\R"));
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public String getFocus() { return focus; }
    public String getSecondaryGroups() { return secondaryGroups; }
    public String getEquipment() { return equipment; }
    public String getDescription() { return description; }
    public String getInstructions() { return instructions; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public Instant getCreatedAt() { return createdAt; }
}

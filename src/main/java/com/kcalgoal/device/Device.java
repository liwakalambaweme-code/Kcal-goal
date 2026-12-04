package com.kcalgoal.device;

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
import java.util.UUID;

/** A phone or tablet the person uses. Only the primary device's steps count. */
@Entity
@Table(name = "devices")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    @Column(name = "is_primary", nullable = false)
    private boolean primaryDevice;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant lastSeenAt;

    protected Device() {
        // for JPA
    }

    public Device(UUID userId, String name, Platform platform, boolean primaryDevice) {
        this.userId = userId;
        this.name = name;
        this.platform = platform;
        this.primaryDevice = primaryDevice;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void setPrimaryDevice(boolean primaryDevice) { this.primaryDevice = primaryDevice; }
    public void seen(Instant now) { this.lastSeenAt = now; }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public Platform getPlatform() { return platform; }
    public boolean isPrimaryDevice() { return primaryDevice; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastSeenAt() { return lastSeenAt; }
}

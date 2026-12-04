package com.kcalgoal.support;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

/** How to reach customer support. There is exactly one row (id = 1). */
@Entity
@Table(name = "support_info")
public class SupportInfo {

    public static final int ROW_ID = 1;

    @Id
    private Integer id = ROW_ID;

    @Column(nullable = false)
    private String email;

    private String phone;
    private String hours;
    private String website;

    @Column(nullable = false)
    private Instant updatedAt;

    protected SupportInfo() {
        // for JPA
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public Integer getId() { return id; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getHours() { return hours; }
    public String getWebsite() { return website; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setHours(String hours) { this.hours = hours; }
    public void setWebsite(String website) { this.website = website; }
}

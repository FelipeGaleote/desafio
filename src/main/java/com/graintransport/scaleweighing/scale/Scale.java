package com.graintransport.scaleweighing.scale;

import com.graintransport.scaleweighing.branch.Branch;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "scale")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Scale {

    /**
     * Business key: o mesmo "id" enviado pelo ESP32 no payload de weighing.
     */
    @Id
    private String id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(nullable = false)
    private String description;

    @Column(name = "tare_tons", nullable = false, precision = 14, scale = 3)
    private BigDecimal tareTons;

    @Column(name = "api_key_hash", nullable = false)
    private String apiKeyHash;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Scale(String id, Branch branch, String description, BigDecimal tareTons, String apiKeyHash) {
        this.id = id;
        this.branch = branch;
        this.description = description;
        this.tareTons = tareTons;
        this.apiKeyHash = apiKeyHash;
        this.active = true;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}

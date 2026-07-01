package com.graintransport.scaleweighing.stock;

import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.graintype.GrainType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "branch_grain_stock", uniqueConstraints = @UniqueConstraint(columnNames = {"branch_id", "grain_type_id"}))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BranchGrainStock {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "grain_type_id", nullable = false)
    private GrainType grainType;

    @Column(name = "available_quantity_tons", nullable = false, precision = 14, scale = 3)
    private BigDecimal availableQuantityTons;

    @Column(name = "reference_capacity_tons", nullable = false, precision = 14, scale = 3)
    private BigDecimal referenceCapacityTons;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public BranchGrainStock(Branch branch, GrainType grainType, BigDecimal availableQuantityTons, BigDecimal referenceCapacityTons) {
        this.branch = branch;
        this.grainType = grainType;
        this.availableQuantityTons = availableQuantityTons;
        this.referenceCapacityTons = referenceCapacityTons;
    }

    public void increment(BigDecimal quantityTons) {
        this.availableQuantityTons = this.availableQuantityTons.add(quantityTons);
    }

    @PrePersist
    void onCreate() {
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}

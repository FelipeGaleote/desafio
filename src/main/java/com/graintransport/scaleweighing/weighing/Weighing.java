package com.graintransport.scaleweighing.weighing;

import com.graintransport.scaleweighing.scale.Scale;
import com.graintransport.scaleweighing.truck.Truck;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.graintype.GrainType;
import com.graintransport.scaleweighing.transaction.TransportTransaction;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "weighing")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Weighing {

    @Id
    @GeneratedValue
    private UUID id;

    @OneToOne(optional = false)
    @JoinColumn(name = "transport_transaction_id", nullable = false, unique = true)
    private TransportTransaction transportTransaction;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scale_id", nullable = false)
    private Scale scale;

    @ManyToOne(optional = false)
    @JoinColumn(name = "truck_id", nullable = false)
    private Truck truck;

    @ManyToOne(optional = false)
    @JoinColumn(name = "grain_type_id", nullable = false)
    private GrainType grainType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(nullable = false)
    private String plate;

    @Column(name = "stabilized_gross_weight_tons", nullable = false, precision = 14, scale = 3)
    private BigDecimal stabilizedGrossWeightTons;

    @Column(name = "tare_tons", nullable = false, precision = 14, scale = 3)
    private BigDecimal tareTons;

    @Column(name = "net_weight_tons", nullable = false, precision = 14, scale = 3)
    private BigDecimal netWeightTons;

    @Column(name = "cost_per_ton", nullable = false, precision = 14, scale = 2)
    private BigDecimal costPerTon;

    @Column(name = "total_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalCost;

    @Column(name = "weighing_timestamp", nullable = false)
    private Instant weighingTimestamp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Weighing(TransportTransaction transportTransaction, Scale scale, Truck truck, GrainType grainType,
                    Branch branch, String plate, BigDecimal stabilizedGrossWeightTons, BigDecimal tareTons,
                    BigDecimal costPerTon, Instant weighingTimestamp) {
        this.transportTransaction = transportTransaction;
        this.scale = scale;
        this.truck = truck;
        this.grainType = grainType;
        this.branch = branch;
        this.plate = plate;
        this.stabilizedGrossWeightTons = stabilizedGrossWeightTons;
        this.tareTons = tareTons;
        this.netWeightTons = stabilizedGrossWeightTons.subtract(tareTons);
        this.costPerTon = costPerTon;
        this.totalCost = costPerTon.multiply(this.netWeightTons);
        this.weighingTimestamp = weighingTimestamp;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}

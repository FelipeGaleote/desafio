package com.graintransport.scaleweighing.transaction;

import com.graintransport.scaleweighing.truck.Truck;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.graintype.GrainType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transport_transaction")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransportTransaction {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "truck_id", nullable = false)
    private Truck truck;

    @ManyToOne(optional = false)
    @JoinColumn(name = "grain_type_id", nullable = false)
    private GrainType grainType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransactionStatus status;

    @Column(name = "start_date", nullable = false)
    private Instant startDate;

    @Column(name = "end_date")
    private Instant endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public TransportTransaction(Truck truck, GrainType grainType, Branch branch) {
        this.truck = truck;
        this.grainType = grainType;
        this.branch = branch;
        this.status = TransactionStatus.OPEN;
        this.startDate = Instant.now();
    }

    public void complete() {
        this.status = TransactionStatus.COMPLETED;
        this.endDate = Instant.now();
    }

    public void cancel() {
        this.status = TransactionStatus.CANCELLED;
        this.endDate = Instant.now();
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

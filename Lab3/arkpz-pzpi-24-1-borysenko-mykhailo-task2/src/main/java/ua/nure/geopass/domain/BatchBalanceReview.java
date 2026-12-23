package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Curator explanation for a batch mass-balance discrepancy. */
@Entity
@Table(name = "batch_balance_review")
@Getter
@Setter
public class BatchBalanceReview {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Batch batch;
    @Column(nullable = false, length = 2000)
    private String explanation;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by")
    private AppUser recordedBy;
    @Column(name = "recorded_at")
    private Instant recordedAt;
}


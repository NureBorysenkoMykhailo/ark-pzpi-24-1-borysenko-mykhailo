package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A sample passport with its life-cycle state. */
@Entity
@Table(name = "sample")
@Getter
@Setter
public class Sample {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String code;
    private String name;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Batch batch;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SampleType sampleType;
    @Enumerated(EnumType.STRING)
    private SampleState state = SampleState.REGISTERED;
    private String tagCode;
    private String description;
    /** Record version used for optimistic locking. */
    @Version
    private long version;
    private Instant createdAt = Instant.now();

    /**
     * Moves the sample to a new state.
     *
     * @throws InvalidStateTransitionException if the transition is not allowed
     */
    public void moveTo(SampleState target) {
        if (!state.canMoveTo(target)) {
            throw new InvalidStateTransitionException(state, target);
        }
        state = target;
    }
}

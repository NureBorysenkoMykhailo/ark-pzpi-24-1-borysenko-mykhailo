package ua.nure.geopass.domain;

/** Life-cycle states of a sample. */
public enum SampleState {
    REGISTERED, MARKED, MEASURED, STORED, WRITTEN_OFF;

    /** Tells whether a transition from this state to the target state is allowed. */
    public boolean canMoveTo(SampleState target) {
        return switch (this) {
            case REGISTERED -> target == MARKED || target == WRITTEN_OFF;
            case MARKED -> target == MEASURED || target == WRITTEN_OFF;
            case MEASURED -> target == STORED || target == WRITTEN_OFF;
            case STORED -> target == MEASURED || target == WRITTEN_OFF;
            case WRITTEN_OFF -> false;
        };
    }
}

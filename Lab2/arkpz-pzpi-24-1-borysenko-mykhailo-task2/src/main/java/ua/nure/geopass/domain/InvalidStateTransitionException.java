package ua.nure.geopass.domain;

/** Thrown when a sample is asked to make a state transition that is not allowed. */
public class InvalidStateTransitionException extends RuntimeException {
    public InvalidStateTransitionException(SampleState from, SampleState to) {
        super("Transition " + from + " -> " + to + " is not allowed");
    }
}

package ua.nure.geopass.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SampleStateTest {
    @Test
    void registeredSampleCanBeMarkedButNotStored() {
        assertTrue(SampleState.REGISTERED.canMoveTo(SampleState.MARKED));
        assertFalse(SampleState.REGISTERED.canMoveTo(SampleState.STORED));
    }

    @Test
    void writtenOffSampleCannotChangeState() {
        for (SampleState target : SampleState.values()) {
            assertFalse(SampleState.WRITTEN_OFF.canMoveTo(target));
        }
    }

    @Test
    void invalidTransitionIsRejectedAndStateIsKept() {
        var sample = new Sample();
        assertThrows(InvalidStateTransitionException.class, () -> sample.moveTo(SampleState.STORED));
        assertEquals(SampleState.REGISTERED, sample.getState());
    }
}

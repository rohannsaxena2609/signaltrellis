package com.signaltrellis.health;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class HealthControllerTest {

    @Test
    void healthResponseIdentifiesRunningService() {
        Instant before = Instant.now();
        var response = new HealthController().health();
        Instant after = Instant.now();

        assertEquals("ok", response.status());
        assertEquals("SignalTrellis API", response.service());
        assertFalse(response.timestamp().isBefore(before));
        assertFalse(response.timestamp().isAfter(after));
    }
}

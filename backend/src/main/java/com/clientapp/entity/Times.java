package com.clientapp.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Server clock, truncated to microseconds to match MySQL DATETIME(6) precision. */
public final class Times {

    private Times() {
    }

    public static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}

package com.clientapp.dto;

import java.time.Instant;

public final class SessionDtos {

    private SessionDtos() {
    }

    public record SessionInfo(String id, Instant createdAt, Instant lastAccessedAt, String userAgent, boolean current) { }
}

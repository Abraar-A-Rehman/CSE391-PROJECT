package com.clientapp.dto;

import com.clientapp.entity.ClientStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Read-only summary for the dashboard home page. Everything in it belongs to the caller's firm. */
public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record DashboardResponse(
            long totalClients,
            Map<ClientStatus, Long> byStatus,
            long newClientsLast30Days,
            long notesLast30Days,
            List<WeekCount> newClientsByWeek,
            List<TagCount> topTags,
            List<RecentClient> recentClients,
            List<RecentNote> recentNotes) { }

    /** Number of clients created in the week starting on {@code weekStart} (Monday, UTC). */
    public record WeekCount(LocalDate weekStart, long count) { }

    public record TagCount(String tag, long count) { }

    public record RecentClient(Long id, String name, String company, ClientStatus status, Instant updatedAt) { }

    public record RecentNote(Long id, Long clientId, String clientName, String authorName, String excerpt,
                             Instant createdAt) { }
}

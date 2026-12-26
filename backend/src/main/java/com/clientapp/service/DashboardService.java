package com.clientapp.service;

import com.clientapp.dto.DashboardDtos.DashboardResponse;
import com.clientapp.dto.DashboardDtos.RecentClient;
import com.clientapp.dto.DashboardDtos.RecentNote;
import com.clientapp.dto.DashboardDtos.TagCount;
import com.clientapp.dto.DashboardDtos.WeekCount;
import com.clientapp.entity.Client;
import com.clientapp.entity.ClientNote;
import com.clientapp.entity.ClientStatus;
import com.clientapp.entity.Times;
import com.clientapp.repository.ClientNoteRepository;
import com.clientapp.repository.ClientRepository;
import com.clientapp.security.CurrentUser;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds the dashboard summary. Like every other service it reads the firm from the session
 * and passes it to each query, so one firm never sees another firm's numbers.
 * Archived clients are left out, the same as in the default client list.
 */
@Service
public class DashboardService {

    static final int WEEKS = 8;
    private static final int EXCERPT_LENGTH = 140;

    private final ClientRepository clients;
    private final ClientNoteRepository notes;

    public DashboardService(ClientRepository clients, ClientNoteRepository notes) {
        this.clients = clients;
        this.notes = notes;
    }

    @Transactional(readOnly = true)
    public DashboardResponse summary() {
        Long firmId = CurrentUser.firmId();
        Instant now = Times.now();

        Map<ClientStatus, Long> byStatus = new EnumMap<>(ClientStatus.class);
        for (ClientStatus s : ClientStatus.values()) {
            byStatus.put(s, 0L);
        }
        for (Object[] row : clients.countByStatus(firmId)) {
            byStatus.put((ClientStatus) row[0], (Long) row[1]);
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        // Weekly buckets (Monday to Sunday, UTC), oldest first, ending with the current week.
        LocalDate thisWeek = LocalDate.ofInstant(now, ZoneOffset.UTC).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate firstWeek = thisWeek.minusWeeks(WEEKS - 1L);
        long[] perWeek = new long[WEEKS];
        Instant since30 = now.minus(Duration.ofDays(30));
        Instant sinceWeeks = firstWeek.atStartOfDay(ZoneOffset.UTC).toInstant();
        long new30 = 0;
        for (Instant created : clients.findCreatedAtSince(firmId, sinceWeeks.isBefore(since30) ? sinceWeeks : since30)) {
            if (!created.isBefore(since30)) {
                new30++;
            }
            long index = ChronoUnit.WEEKS.between(firstWeek, LocalDate.ofInstant(created, ZoneOffset.UTC));
            if (!created.isBefore(sinceWeeks) && index >= 0 && index < WEEKS) {
                perWeek[(int) index]++;
            }
        }
        List<WeekCount> weeks = new ArrayList<>(WEEKS);
        for (int i = 0; i < WEEKS; i++) {
            weeks.add(new WeekCount(firstWeek.plusWeeks(i), perWeek[i]));
        }

        List<TagCount> topTags = clients.countTags(firmId, PageRequest.of(0, 8)).stream()
                .map(row -> new TagCount((String) row[0], (Long) row[1]))
                .toList();

        List<RecentClient> recentClients = clients.findTop5ByFirmIdAndArchivedAtIsNullOrderByUpdatedAtDescIdDesc(firmId).stream()
                .map(c -> new RecentClient(c.getId(), c.getName(), c.getCompany(), c.getStatus(), c.getUpdatedAt()))
                .toList();

        List<ClientNote> latestNotes = notes.findLatestForActiveClients(firmId, PageRequest.of(0, 5));
        Map<Long, String> clientNames = clients.findAllByFirmIdAndIdIn(firmId,
                        latestNotes.stream().map(ClientNote::getClientId).distinct().toList()).stream()
                .collect(Collectors.toMap(Client::getId, Client::getName, (a, b) -> a));
        List<RecentNote> recentNotes = latestNotes.stream()
                .filter(n -> clientNames.containsKey(n.getClientId()))
                .map(n -> new RecentNote(n.getId(), n.getClientId(), clientNames.get(n.getClientId()),
                        n.getAuthor().getFullName(), excerpt(n.getBody()), n.getCreatedAt()))
                .toList();

        long notes30 = notes.countForActiveClientsSince(firmId, since30);

        return new DashboardResponse(total, byStatus, new30, notes30, weeks, topTags, recentClients, recentNotes);
    }

    private static String excerpt(String body) {
        String oneLine = body.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= EXCERPT_LENGTH ? oneLine : oneLine.substring(0, EXCERPT_LENGTH - 1) + "…";
    }

}

package com.clientapp.service;

import com.clientapp.dto.ClientDtos.ClientRequest;
import com.clientapp.dto.ClientDtos.ClientResponse;
import com.clientapp.dto.ClientDtos.PortalUserResponse;
import com.clientapp.dto.PageResponse;
import com.clientapp.entity.AuditAction;
import com.clientapp.entity.Client;
import com.clientapp.entity.ClientStatus;
import com.clientapp.entity.User;
import com.clientapp.exception.BadRequestException;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.ClientCaseRepository;
import com.clientapp.repository.ClientRepository;
import com.clientapp.repository.InvitationRepository;
import com.clientapp.repository.UserRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Client CRUD. Every method reads the firm from the session (CurrentUser) and every
 * lookup is "by id AND firm". A client id from another firm therefore behaves exactly
 * like an id that does not exist (404), so no information leaks between firms.
 */
@Service
public class ClientService {

    private static final Map<String, String> SORTABLE = Map.of(
            "name", "name", "company", "company", "status", "status",
            "createdAt", "createdAt", "updatedAt", "updatedAt");

    private final ClientRepository clients;
    private final UserRepository users;
    private final AuditService audit;
    private final CaseService caseService;
    private final ClientCaseRepository cases;
    private final InvitationRepository invitations;

    public ClientService(ClientRepository clients, UserRepository users, AuditService audit, CaseService caseService,
                         ClientCaseRepository cases, InvitationRepository invitations) {
        this.clients = clients;
        this.users = users;
        this.audit = audit;
        this.caseService = caseService;
        this.cases = cases;
        this.invitations = invitations;
    }

    @Transactional(readOnly = true)
    public PageResponse<ClientResponse> search(String q, ClientStatus status, String tag, Boolean archived,
                                               int page, int size, String sort, String direction) {
        String pattern = (q == null || q.isBlank()) ? null : "%" + escapeLike(q.trim().toLowerCase(Locale.ROOT)) + "%";
        String tagFilter = (tag == null || tag.isBlank()) ? null : tag.trim().toLowerCase(Locale.ROOT);
        String sortField = SORTABLE.getOrDefault(sort == null ? "" : sort, "name");
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
                Sort.by(dir, sortField).and(Sort.by("id")));
        return PageResponse.of(clients.search(CurrentUser.firmId(), pattern, status, tagFilter, archived, pageable),
                ClientResponse::from);
    }

    @Transactional(readOnly = true)
    public ClientResponse get(Long id) {
        return ClientResponse.from(load(id));
    }

    @Transactional(readOnly = true)
    public List<String> tags() {
        return clients.findDistinctTags(CurrentUser.firmId());
    }

    @Transactional
    public ClientResponse create(ClientRequest req) {
        AppUserPrincipal me = CurrentUser.get();
        User creator = users.findByIdAndFirmId(me.getUserId(), me.getFirmId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        Client client = new Client(creator);
        apply(client, req);
        clients.saveAndFlush(client);
        audit.recordClientAction(AuditAction.CLIENT_CREATED, client, null);
        return ClientResponse.from(client);
    }

    @Transactional
    public ClientResponse update(Long id, ClientRequest req) {
        if (req.version() == null) {
            throw new BadRequestException("version is required when updating a client.");
        }
        Client client = load(id);
        if (client.isArchived()) {
            throw new ConflictException("This client is archived. Restore it before making changes.");
        }
        if (client.getVersion() != req.version()) {
            throw new ConflictException("This client was changed by someone else. Reload it and try again.");
        }
        Map<String, Object> before = snapshot(client);
        apply(client, req);
        Map<String, Object> changes = diff(before, snapshot(client));
        clients.saveAndFlush(client);
        if (!changes.isEmpty()) {
            audit.recordClientAction(AuditAction.CLIENT_UPDATED, client, changes);
        }
        return ClientResponse.from(client);
    }

    /**
     * Archives a client (instead of deleting it). Its open cases are archived too, and every
     * step is written to the audit log and to each case's history.
     */
    @Transactional
    public ClientResponse archive(Long id) {
        Client client = load(id);
        if (client.isArchived()) {
            throw new ConflictException("This client is already archived.");
        }
        client.archive();
        clients.saveAndFlush(client);
        audit.recordClientAction(AuditAction.CLIENT_ARCHIVED, client, null);
        caseService.archiveAllForClient(client);
        return ClientResponse.from(client);
    }

    /** Restores a client and the cases that were archived together with it. */
    @Transactional
    public ClientResponse restore(Long id) {
        Client client = load(id);
        if (!client.isArchived()) {
            throw new ConflictException("This client is not archived.");
        }
        client.restore();
        clients.saveAndFlush(client);
        audit.recordClientAction(AuditAction.CLIENT_RESTORED, client, null);
        caseService.restoreAllForClient(client);
        return ClientResponse.from(client);
    }

    @Transactional(readOnly = true)
    public List<PortalUserResponse> portalUsers(Long id) {
        Client client = load(id);
        return users.findAllByFirmIdAndClientIdOrderByFullNameAsc(CurrentUser.firmId(), client.getId()).stream()
                .map(u -> new PortalUserResponse(u.getId(), u.getEmail(), u.getFullName(), u.isEnabled(), u.getCreatedAt()))
                .toList();
    }

    /**
     * Permanent delete. Only allowed for clients without cases or portal logins, because those
     * must keep their history: archive such clients instead.
     */
    @Transactional
    public void delete(Long id) {
        Client client = load(id);
        Long firmId = CurrentUser.firmId();
        if (cases.existsByFirmIdAndClientId(firmId, id) || users.existsByFirmIdAndClientId(firmId, id)) {
            throw new ConflictException("This client has cases or portal logins. Archive the client instead.");
        }
        invitations.deleteAllForClient(firmId, id);
        // Audit first, inside the same transaction, while the client's name is still available.
        audit.recordClientAction(AuditAction.CLIENT_DELETED, client, null);
        clients.delete(client);
    }

    /** Loads a client of the current firm, or 404. Used by notes too. */
    Client load(Long id) {
        return clients.findByIdAndFirmId(id, CurrentUser.firmId())
                .orElseThrow(() -> new NotFoundException("Client not found."));
    }

    private static void apply(Client c, ClientRequest req) {
        c.setName(req.name().trim());
        c.setCompany(blankToNull(req.company()));
        c.setEmail(req.email() == null || req.email().isBlank() ? null : req.email().trim().toLowerCase(Locale.ROOT));
        c.setPhone(blankToNull(req.phone()));
        c.setAddress(blankToNull(req.address()));
        c.setNotes(blankToNull(req.notes()));
        c.setStatus(req.status());
        Set<String> tags = req.tags() == null ? Set.of() : req.tags().stream()
                .map(t -> t.trim().toLowerCase(Locale.ROOT))
                .filter(t -> !t.isEmpty())
                .collect(Collectors.toCollection(TreeSet::new));
        c.replaceTags(tags);
    }

    private static Map<String, Object> snapshot(Client c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", c.getName());
        m.put("company", c.getCompany());
        m.put("email", c.getEmail());
        m.put("phone", c.getPhone());
        m.put("address", c.getAddress());
        m.put("notes", c.getNotes());
        m.put("status", c.getStatus().name());
        m.put("tags", String.join(", ", c.getTags()));
        return m;
    }

    private static Map<String, Object> diff(Map<String, Object> before, Map<String, Object> after) {
        Map<String, Object> changes = new LinkedHashMap<>();
        before.forEach((field, oldValue) -> {
            Object newValue = after.get(field);
            if (!Objects.equals(oldValue, newValue)) {
                if ("notes".equals(field)) {
                    changes.put(field, "changed");
                } else {
                    Map<String, Object> pair = new LinkedHashMap<>();
                    pair.put("from", oldValue);
                    pair.put("to", newValue);
                    changes.put(field, pair);
                }
            }
        });
        return changes;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Escapes LIKE wildcards so user input is matched literally ('!' is the escape char in the query). */
    static String escapeLike(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}

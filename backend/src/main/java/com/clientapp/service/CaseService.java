package com.clientapp.service;

import com.clientapp.dto.CaseDtos.AssigneeResponse;
import com.clientapp.dto.CaseDtos.CaseEventResponse;
import com.clientapp.dto.CaseDtos.CaseNoteRequest;
import com.clientapp.dto.CaseDtos.CaseResponse;
import com.clientapp.dto.CaseDtos.CreateCaseRequest;
import com.clientapp.dto.CaseDtos.UpdateCaseRequest;
import com.clientapp.dto.PageResponse;
import com.clientapp.entity.AuditAction;
import com.clientapp.entity.CaseEvent;
import com.clientapp.entity.CaseEventType;
import com.clientapp.entity.CaseStatus;
import com.clientapp.entity.CaseType;
import com.clientapp.entity.Client;
import com.clientapp.entity.ClientCase;
import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import com.clientapp.exception.BadRequestException;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.CaseEventRepository;
import com.clientapp.repository.CaseTypeRepository;
import com.clientapp.repository.ClientCaseRepository;
import com.clientapp.repository.ClientRepository;
import com.clientapp.repository.UserRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cases for staff (Admins and Members). Same tenant rules as clients: the firm always comes from
 * the session, every lookup is "by id AND firm", and an id from another firm gives 404.
 *
 * <p>Every change writes an entry to the case's history (case_events) and to the firm's audit log,
 * in the same transaction as the change itself.
 */
@Service
public class CaseService {

    private static final Map<String, String> SORTABLE = Map.of(
            "reference", "reference", "title", "title", "status", "status", "dueDate", "dueDate",
            "createdAt", "createdAt", "updatedAt", "updatedAt");

    private final ClientCaseRepository cases;
    private final ClientRepository clients;
    private final CaseTypeRepository types;
    private final UserRepository users;
    private final CaseEventRepository events;
    private final CaseReferenceGenerator references;
    private final AuditService audit;

    public CaseService(ClientCaseRepository cases, ClientRepository clients, CaseTypeRepository types,
                       UserRepository users, CaseEventRepository events, CaseReferenceGenerator references,
                       AuditService audit) {
        this.cases = cases;
        this.clients = clients;
        this.types = types;
        this.users = users;
        this.events = events;
        this.references = references;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<CaseResponse> search(String q, CaseStatus status, Long typeId, Long clientId, Boolean archived,
                                             int page, int size, String sort, String direction) {
        String pattern = (q == null || q.isBlank()) ? null
                : "%" + ClientService.escapeLike(q.trim().toLowerCase(Locale.ROOT)) + "%";
        String sortField = SORTABLE.getOrDefault(sort == null ? "" : sort, "updatedAt");
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
                Sort.by(dir, sortField).and(Sort.by("id")));
        return PageResponse.of(cases.search(CurrentUser.firmId(), pattern, status, typeId, clientId, archived, pageable),
                CaseResponse::from);
    }

    @Transactional(readOnly = true)
    public CaseResponse get(Long id) {
        return CaseResponse.from(load(id));
    }

    @Transactional(readOnly = true)
    public List<CaseEventResponse> history(Long id) {
        ClientCase k = load(id);
        return events.findAllByFirmIdAndCaseIdOrderByCreatedAtDescIdDesc(CurrentUser.firmId(), k.getId()).stream()
                .map(CaseEventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AssigneeResponse> assignees() {
        return users.findAllByFirmIdAndRoleInAndEnabledTrueOrderByFullNameAsc(CurrentUser.firmId(),
                        List.of(Role.ADMIN, Role.MEMBER)).stream()
                .map(u -> new AssigneeResponse(u.getId(), u.getFullName())).toList();
    }

    @Transactional
    public CaseResponse create(CreateCaseRequest req) {
        AppUserPrincipal me = CurrentUser.get();
        Long firmId = me.getFirmId();
        User creator = users.findByIdAndFirmId(me.getUserId(), firmId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Client client = clients.findByIdAndFirmId(req.clientId(), firmId)
                .orElseThrow(() -> new NotFoundException("Client not found."));
        if (client.isArchived()) {
            throw new ConflictException("This client is archived. Restore the client before adding cases.");
        }
        CaseType type = activeType(req.caseTypeId());
        User assignee = assignee(req.assignedToId());

        ClientCase k = new ClientCase(references.next(firmId), client, creator);
        k.setCaseType(type);
        k.setTitle(req.title().trim());
        k.setDescription(blankToNull(req.description()));
        k.setStatus(req.status() == null ? CaseStatus.OPEN : req.status());
        k.setAssignedTo(assignee);
        k.setDueDate(req.dueDate());
        cases.saveAndFlush(k);

        record(k, CaseEventType.CREATED, "Case opened: " + type.getName() + " (" + k.getStatus().label() + ")", true);
        if (assignee != null) {
            record(k, CaseEventType.ASSIGNED, "Assigned to " + assignee.getFullName(), false);
        }
        audit.recordCaseAction(AuditAction.CASE_CREATED, k, null);
        return CaseResponse.from(k);
    }

    @Transactional
    public CaseResponse update(Long id, UpdateCaseRequest req) {
        ClientCase k = loadEditable(id);
        if (k.getVersion() != req.version()) {
            throw new ConflictException("This case was changed by someone else. Reload it and try again.");
        }
        Map<String, Object> before = snapshot(k);
        CaseStatus oldStatus = k.getStatus();
        User oldAssignee = k.getAssignedTo();

        if (!k.getCaseType().getId().equals(req.caseTypeId())) {
            k.setCaseType(activeType(req.caseTypeId()));
        }
        k.setTitle(req.title().trim());
        k.setDescription(blankToNull(req.description()));
        k.setStatus(req.status());
        k.setAssignedTo(assignee(req.assignedToId()));
        k.setDueDate(req.dueDate());

        Map<String, Object> changes = diff(before, snapshot(k));
        cases.saveAndFlush(k);
        if (changes.isEmpty()) {
            return CaseResponse.from(k);
        }

        if (oldStatus != k.getStatus()) {
            recordStatusChange(k, oldStatus);
        }
        if (!sameUser(oldAssignee, k.getAssignedTo())) {
            recordAssignment(k);
        }
        List<String> otherFields = new ArrayList<>();
        changes.keySet().forEach(f -> {
            if (!f.equals("status") && !f.equals("assignedTo")) {
                otherFields.add(FIELD_LABELS.getOrDefault(f, f));
            }
        });
        if (!otherFields.isEmpty()) {
            record(k, CaseEventType.UPDATED, "Changed " + String.join(", ", otherFields), false);
        }
        audit.recordCaseAction(AuditAction.CASE_UPDATED, k, changes);
        return CaseResponse.from(k);
    }

    /** Quick stage change (the "progress" buttons on the case page). */
    @Transactional
    public CaseResponse changeStatus(Long id, CaseStatus status) {
        ClientCase k = loadEditable(id);
        CaseStatus old = k.getStatus();
        if (old == status) {
            return CaseResponse.from(k);
        }
        k.setStatus(status);
        cases.saveAndFlush(k);
        recordStatusChange(k, old);
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("status", fromTo(old.name(), status.name()));
        audit.recordCaseAction(AuditAction.CASE_UPDATED, k, changes);
        return CaseResponse.from(k);
    }

    /** Adds a note to the case timeline. Notes are internal unless visibleToClient is true. */
    @Transactional
    public CaseEventResponse addNote(Long id, CaseNoteRequest req) {
        ClientCase k = loadEditable(id);
        CaseEvent event = record(k, CaseEventType.NOTE, req.body().trim(), Boolean.TRUE.equals(req.visibleToClient()));
        return CaseEventResponse.from(event);
    }

    @Transactional
    public CaseResponse archive(Long id) {
        ClientCase k = load(id);
        if (k.isArchived()) {
            throw new ConflictException("This case is already archived.");
        }
        k.archive(false);
        cases.saveAndFlush(k);
        record(k, CaseEventType.ARCHIVED, "Case archived", false);
        audit.recordCaseAction(AuditAction.CASE_ARCHIVED, k, null);
        return CaseResponse.from(k);
    }

    @Transactional
    public CaseResponse restore(Long id) {
        ClientCase k = load(id);
        if (!k.isArchived()) {
            throw new ConflictException("This case is not archived.");
        }
        if (k.getClient().isArchived()) {
            throw new ConflictException("This case's client is archived. Restore the client first.");
        }
        k.restore();
        cases.saveAndFlush(k);
        record(k, CaseEventType.RESTORED, "Case restored", false);
        audit.recordCaseAction(AuditAction.CASE_RESTORED, k, null);
        return CaseResponse.from(k);
    }

    /** Called when a client is archived: archives its open cases and remembers why. */
    @Transactional(propagation = Propagation.MANDATORY)
    public int archiveAllForClient(Client client) {
        List<ClientCase> open = cases.findAllByFirmIdAndClientIdAndArchivedAtIsNull(CurrentUser.firmId(), client.getId());
        for (ClientCase k : open) {
            k.archive(true);
            cases.saveAndFlush(k);
            record(k, CaseEventType.ARCHIVED, "Archived because the client " + client.getName() + " was archived", false);
            audit.recordCaseAction(AuditAction.CASE_ARCHIVED, k, null);
        }
        return open.size();
    }

    /**
     * Called when a client is restored: restores only the cases that were archived together with
     * the client. Cases that someone archived on purpose stay archived.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int restoreAllForClient(Client client) {
        List<ClientCase> archived = cases.findAllByFirmIdAndClientIdAndArchivedWithClientTrue(CurrentUser.firmId(),
                client.getId());
        for (ClientCase k : archived) {
            k.restore();
            cases.saveAndFlush(k);
            record(k, CaseEventType.RESTORED, "Restored together with the client " + client.getName(), false);
            audit.recordCaseAction(AuditAction.CASE_RESTORED, k, null);
        }
        return archived.size();
    }

    // ---------- helpers ----------

    private static final Map<String, String> FIELD_LABELS = Map.of(
            "caseType", "case type", "title", "title", "description", "description", "dueDate", "due date");

    private ClientCase load(Long id) {
        return cases.findByIdAndFirmId(id, CurrentUser.firmId())
                .orElseThrow(() -> new NotFoundException("Case not found."));
    }

    /** Archived cases are read-only until they are restored. */
    private ClientCase loadEditable(Long id) {
        ClientCase k = load(id);
        if (k.isArchived()) {
            throw new ConflictException("This case is archived. Restore it before making changes.");
        }
        return k;
    }

    private CaseType activeType(Long typeId) {
        CaseType type = types.findByIdAndFirmId(typeId, CurrentUser.firmId())
                .orElseThrow(() -> new NotFoundException("Case type not found."));
        if (!type.isActive()) {
            throw new BadRequestException("This case type is inactive. Choose another type.");
        }
        return type;
    }

    private User assignee(Long userId) {
        if (userId == null) {
            return null;
        }
        User user = users.findByIdAndFirmId(userId, CurrentUser.firmId())
                .orElseThrow(() -> new NotFoundException("Assignee not found."));
        if (!user.getRole().isStaff() || !user.isEnabled()) {
            throw new BadRequestException("Cases can only be assigned to active staff members.");
        }
        return user;
    }

    private CaseEvent record(ClientCase k, CaseEventType type, String details, boolean visibleToClient) {
        AppUserPrincipal me = CurrentUser.get();
        return events.save(new CaseEvent(k.getId(), me.getUserId(), me.getFullName(), type, details, visibleToClient));
    }

    private void recordStatusChange(ClientCase k, CaseStatus old) {
        record(k, CaseEventType.STATUS_CHANGED,
                "Status changed from " + old.label() + " to " + k.getStatus().label(), true);
    }

    private void recordAssignment(ClientCase k) {
        User a = k.getAssignedTo();
        record(k, CaseEventType.ASSIGNED, a == null ? "Unassigned" : "Assigned to " + a.getFullName(), false);
    }

    private static boolean sameUser(User a, User b) {
        return Objects.equals(a == null ? null : a.getId(), b == null ? null : b.getId());
    }

    private static Map<String, Object> snapshot(ClientCase k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("caseType", k.getCaseType().getName());
        m.put("title", k.getTitle());
        m.put("description", k.getDescription());
        m.put("status", k.getStatus().name());
        m.put("assignedTo", k.getAssignedTo() == null ? null : k.getAssignedTo().getFullName());
        m.put("dueDate", k.getDueDate() == null ? null : k.getDueDate().toString());
        return m;
    }

    private static Map<String, Object> diff(Map<String, Object> before, Map<String, Object> after) {
        Map<String, Object> changes = new LinkedHashMap<>();
        before.forEach((field, oldValue) -> {
            Object newValue = after.get(field);
            if (!Objects.equals(oldValue, newValue)) {
                changes.put(field, "description".equals(field) ? "changed" : fromTo(oldValue, newValue));
            }
        });
        return changes;
    }

    private static Map<String, Object> fromTo(Object from, Object to) {
        Map<String, Object> pair = new LinkedHashMap<>();
        pair.put("from", from);
        pair.put("to", to);
        return pair;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

package com.clientapp.controller;

import com.clientapp.dto.CaseDtos.AssigneeResponse;
import com.clientapp.dto.CaseDtos.CaseEventResponse;
import com.clientapp.dto.CaseDtos.CaseNoteRequest;
import com.clientapp.dto.CaseDtos.CaseResponse;
import com.clientapp.dto.CaseDtos.ChangeStatusRequest;
import com.clientapp.dto.CaseDtos.CreateCaseRequest;
import com.clientapp.dto.CaseDtos.UpdateCaseRequest;
import com.clientapp.dto.PageResponse;
import com.clientapp.entity.CaseStatus;
import com.clientapp.service.CaseService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff only (ADMIN and MEMBER, see SecurityConfig). There is no delete: cases are archived. */
@RestController
@Validated
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService cases;

    public CaseController(CaseService cases) {
        this.cases = cases;
    }

    /** archived: "false" (default) = active cases, "true" = archived cases, "all" = both. */
    @GetMapping
    public PageResponse<CaseResponse> search(@RequestParam(required = false) @Size(max = 100) String q,
                                             @RequestParam(required = false) CaseStatus status,
                                             @RequestParam(required = false) Long typeId,
                                             @RequestParam(required = false) Long clientId,
                                             @RequestParam(defaultValue = "false") @Pattern(regexp = "true|false|all") String archived,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(defaultValue = "updatedAt") String sort,
                                             @RequestParam(defaultValue = "desc") String direction) {
        return cases.search(q, status, typeId, clientId, ArchiveFilter.parse(archived), page, size, sort, direction);
    }

    @GetMapping("/assignees")
    public List<AssigneeResponse> assignees() {
        return cases.assignees();
    }

    @PostMapping
    public ResponseEntity<CaseResponse> create(@Valid @RequestBody CreateCaseRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cases.create(req));
    }

    @GetMapping("/{id}")
    public CaseResponse get(@PathVariable Long id) {
        return cases.get(id);
    }

    @PutMapping("/{id}")
    public CaseResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCaseRequest req) {
        return cases.update(id, req);
    }

    @PostMapping("/{id}/status")
    public CaseResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest req) {
        return cases.changeStatus(id, req.status());
    }

    @GetMapping("/{id}/history")
    public List<CaseEventResponse> history(@PathVariable Long id) {
        return cases.history(id);
    }

    @PostMapping("/{id}/notes")
    public ResponseEntity<CaseEventResponse> addNote(@PathVariable Long id, @Valid @RequestBody CaseNoteRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cases.addNote(id, req));
    }

    @PostMapping("/{id}/archive")
    public CaseResponse archive(@PathVariable Long id) {
        return cases.archive(id);
    }

    @PostMapping("/{id}/restore")
    public CaseResponse restore(@PathVariable Long id) {
        return cases.restore(id);
    }
}

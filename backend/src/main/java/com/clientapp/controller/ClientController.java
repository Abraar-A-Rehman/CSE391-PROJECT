package com.clientapp.controller;

import com.clientapp.dto.ClientDtos.ClientRequest;
import com.clientapp.dto.ClientDtos.ClientResponse;
import com.clientapp.dto.NoteDtos.CreateNoteRequest;
import com.clientapp.dto.NoteDtos.NoteResponse;
import com.clientapp.dto.PageResponse;
import com.clientapp.entity.ClientStatus;
import com.clientapp.service.ClientService;
import com.clientapp.service.NoteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService clients;
    private final NoteService notes;

    public ClientController(ClientService clients, NoteService notes) {
        this.clients = clients;
        this.notes = notes;
    }

    @GetMapping
    public PageResponse<ClientResponse> search(@RequestParam(required = false) @Size(max = 100) String q,
                                               @RequestParam(required = false) ClientStatus status,
                                               @RequestParam(required = false) @Size(max = 40) String tag,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(defaultValue = "name") String sort,
                                               @RequestParam(defaultValue = "asc") String direction) {
        return clients.search(q, status, tag, page, size, sort, direction);
    }

    @GetMapping("/tags")
    public List<String> tags() {
        return clients.tags();
    }

    @PostMapping
    public ResponseEntity<ClientResponse> create(@Valid @RequestBody ClientRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clients.create(req));
    }

    @GetMapping("/{id}")
    public ClientResponse get(@PathVariable Long id) {
        return clients.get(id);
    }

    @PutMapping("/{id}")
    public ClientResponse update(@PathVariable Long id, @Valid @RequestBody ClientRequest req) {
        return clients.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        clients.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/notes")
    public List<NoteResponse> listNotes(@PathVariable Long id) {
        return notes.list(id);
    }

    @PostMapping("/{id}/notes")
    public ResponseEntity<NoteResponse> addNote(@PathVariable Long id, @Valid @RequestBody CreateNoteRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notes.add(id, req));
    }

    @DeleteMapping("/{id}/notes/{noteId}")
    public ResponseEntity<Void> deleteNote(@PathVariable Long id, @PathVariable Long noteId) {
        notes.delete(id, noteId);
        return ResponseEntity.noContent().build();
    }
}

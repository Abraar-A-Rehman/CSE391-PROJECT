package com.clientapp.service;

import com.clientapp.dto.NoteDtos.CreateNoteRequest;
import com.clientapp.dto.NoteDtos.NoteResponse;
import com.clientapp.entity.Client;
import com.clientapp.entity.ClientNote;
import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.ForbiddenException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.ClientNoteRepository;
import com.clientapp.repository.ClientRepository;
import com.clientapp.repository.UserRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {

    private final ClientNoteRepository notes;
    private final ClientRepository clients;
    private final UserRepository users;

    public NoteService(ClientNoteRepository notes, ClientRepository clients, UserRepository users) {
        this.notes = notes;
        this.clients = clients;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> list(Long clientId) {
        Long firmId = CurrentUser.firmId();
        requireClient(clientId, firmId);
        return notes.findAllByFirmIdAndClientIdOrderByCreatedAtDescIdDesc(firmId, clientId).stream()
                .map(NoteResponse::from).toList();
    }

    /** Author = the signed-in user, timestamp = server clock. Neither can be set by the request. */
    @Transactional
    public NoteResponse add(Long clientId, CreateNoteRequest req) {
        AppUserPrincipal me = CurrentUser.get();
        Client client = clients.findByIdAndFirmId(clientId, me.getFirmId())
                .orElseThrow(() -> new NotFoundException("Client not found."));
        if (client.isArchived()) {
            throw new ConflictException("This client is archived. Restore it before adding notes.");
        }
        User author = users.findByIdAndFirmId(me.getUserId(), me.getFirmId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        ClientNote note = notes.saveAndFlush(new ClientNote(clientId, author, req.body().trim()));
        return NoteResponse.from(note);
    }

    /** The note's author or an Admin may delete a note. */
    @Transactional
    public void delete(Long clientId, Long noteId) {
        AppUserPrincipal me = CurrentUser.get();
        ClientNote note = notes.findByIdAndFirmIdAndClientId(noteId, me.getFirmId(), clientId)
                .orElseThrow(() -> new NotFoundException("Note not found."));
        boolean isAuthor = note.getAuthor().getId().equals(me.getUserId());
        if (!isAuthor && me.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only the author or an admin can delete this note.");
        }
        notes.delete(note);
    }

    private void requireClient(Long clientId, Long firmId) {
        if (!clients.existsByIdAndFirmId(clientId, firmId)) {
            throw new NotFoundException("Client not found.");
        }
    }
}

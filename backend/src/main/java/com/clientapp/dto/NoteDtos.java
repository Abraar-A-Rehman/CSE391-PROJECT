package com.clientapp.dto;

import com.clientapp.entity.ClientNote;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class NoteDtos {

    private NoteDtos() {
    }

    /** Only the text. Author and timestamp are always set by the server. */
    public record CreateNoteRequest(@NotBlank @Size(max = 5000) String body) { }

    public record NoteResponse(Long id, Long clientId, String body, Long authorId, String authorName, Instant createdAt) {
        public static NoteResponse from(ClientNote n) {
            return new NoteResponse(n.getId(), n.getClientId(), n.getBody(), n.getAuthor().getId(),
                    n.getAuthor().getFullName(), n.getCreatedAt());
        }
    }
}

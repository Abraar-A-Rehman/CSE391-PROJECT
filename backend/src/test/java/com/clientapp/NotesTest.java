package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Module 5 + acceptance Test 3 (notes with correct author and timestamp). */
class NotesTest extends IntegrationTestBase {

    @Test
    void test3_noteHasServerGeneratedAuthorAndTimestamp() {
        TestDevice admin = registerFirm("Notes Firm", uniqueEmail("notes"));
        long clientId = createClient(admin, "Noted Client", "Co");

        Instant before = Instant.now();
        // Attempt to spoof the author and timestamp: these fields must be ignored.
        TestDevice.Response res = admin.post("/api/clients/" + clientId + "/notes", Map.of(
                "body", "Called about tax return", "authorId", 999, "authorName", "Hacker",
                "createdAt", "2001-01-01T00:00:00Z"));
        assertThat(res.status()).as(res.body()).isEqualTo(201);

        JsonNode note = admin.get("/api/clients/" + clientId + "/notes").json().get(0);
        assertThat(note.get("body").asString()).isEqualTo("Called about tax return");
        assertThat(note.get("authorName").asString()).isEqualTo("Notes Firm Admin");
        Instant created = Instant.parse(note.get("createdAt").asString());
        assertThat(created).isBetween(before.minus(Duration.ofSeconds(5)), Instant.now().plus(Duration.ofSeconds(5)));
    }

    @Test
    void notesAreSharedWithinTheFirmNewestFirst() {
        TestDevice admin = registerFirm("Shared Firm", uniqueEmail("shared"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("member"), "MEMBER");
        long clientId = createClient(admin, "Shared Client", "Co");

        admin.post("/api/clients/" + clientId + "/notes", Map.of("body", "first"));
        member.post("/api/clients/" + clientId + "/notes", Map.of("body", "second"));

        JsonNode notes = admin.get("/api/clients/" + clientId + "/notes").json();
        assertThat(notes.size()).isEqualTo(2);
        assertThat(notes.get(0).get("body").asString()).isEqualTo("second");
        assertThat(notes.get(0).get("authorName").asString()).startsWith("Member ");
        assertThat(notes.get(1).get("authorName").asString()).isEqualTo("Shared Firm Admin");
    }

    @Test
    void onlyAuthorOrAdminCanDeleteANote() {
        TestDevice admin = registerFirm("Del Firm", uniqueEmail("del"));
        TestDevice member1 = inviteAndAccept(admin, uniqueEmail("m1"), "MEMBER");
        TestDevice member2 = inviteAndAccept(admin, uniqueEmail("m2"), "MEMBER");
        long clientId = createClient(admin, "C", "Co");
        long noteId = member1.post("/api/clients/" + clientId + "/notes", Map.of("body", "mine")).json().get("id").asLong();

        assertThat(member2.delete("/api/clients/" + clientId + "/notes/" + noteId).status()).isEqualTo(403);
        assertThat(admin.delete("/api/clients/" + clientId + "/notes/" + noteId).status()).isEqualTo(204);
    }

    @Test
    void emptyNoteIsRejected() {
        TestDevice admin = registerFirm("Empty Firm", uniqueEmail("empty"));
        long clientId = createClient(admin, "C", "Co");
        assertThat(admin.post("/api/clients/" + clientId + "/notes", Map.of("body", "  ")).status()).isEqualTo(400);
    }
}

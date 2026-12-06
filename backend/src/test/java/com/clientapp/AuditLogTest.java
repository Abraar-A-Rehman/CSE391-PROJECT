package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Module 7 + acceptance Test 8 (audit logging). */
class AuditLogTest extends IntegrationTestBase {

    @Test
    void test8_deletingAClientIsRecordedWithUserActionRecordAndTimestamp() {
        TestDevice admin = registerFirm("Audit Firm", uniqueEmail("audit"));
        String memberEmail = uniqueEmail("auditm");
        TestDevice member = inviteAndAccept(admin, memberEmail, "MEMBER");
        long id = createClient(admin, "Doomed Client", "Co");

        Instant before = Instant.now();
        assertThat(member.delete("/api/clients/" + id).status()).isEqualTo(204);

        JsonNode entry = admin.get("/api/audit-logs?action=CLIENT_DELETED").json().get("items").get(0);
        assertThat(entry.get("action").asString()).isEqualTo("CLIENT_DELETED");
        assertThat(entry.get("actorEmail").asString()).isEqualTo(memberEmail);
        assertThat(entry.get("actorName").asString()).isEqualTo("Member " + memberEmail);
        assertThat(entry.get("entityType").asString()).isEqualTo("CLIENT");
        assertThat(entry.get("entityId").asLong()).isEqualTo(id);
        assertThat(entry.get("entityLabel").asString()).isEqualTo("Doomed Client");
        assertThat(Instant.parse(entry.get("createdAt").asString()))
                .isBetween(before.minus(Duration.ofSeconds(5)), Instant.now().plus(Duration.ofSeconds(5)));
    }

    @Test
    void createAndUpdateAreRecordedWithFieldChanges() {
        TestDevice admin = registerFirm("Audit Firm 2", uniqueEmail("audit2"));
        long id = createClient(admin, "Tracked", "Old Co");
        Map<String, Object> body = new HashMap<>(clientBody("Tracked", "New Co"));
        body.put("version", 0);
        admin.put("/api/clients/" + id, body);

        JsonNode items = admin.get("/api/audit-logs?entityId=" + id).json().get("items");
        assertThat(items.size()).isEqualTo(2);
        assertThat(items.get(0).get("action").asString()).isEqualTo("CLIENT_UPDATED");
        assertThat(items.get(0).get("changes").asString()).contains("\"company\"", "Old Co", "New Co");
        assertThat(items.get(1).get("action").asString()).isEqualTo("CLIENT_CREATED");
    }

    @Test
    void auditHistoryCannotBeChangedThroughTheApi() {
        TestDevice admin = registerFirm("Audit Firm 3", uniqueEmail("audit3"));
        createClient(admin, "X", "Co");
        long auditId = admin.get("/api/audit-logs").json().get("items").get(0).get("id").asLong();

        assertThat(admin.delete("/api/audit-logs/" + auditId).status()).isIn(404, 405);
        assertThat(admin.put("/api/audit-logs/" + auditId, Map.of("action", "CLIENT_CREATED")).status()).isIn(404, 405);
        assertThat(admin.post("/api/audit-logs", Map.of("action", "CLIENT_CREATED")).status()).isIn(404, 405);
        assertThat(jdbc.queryForObject("select count(*) from audit_logs", Integer.class)).isEqualTo(1);
    }

    @Test
    void membersCannotReadAuditLogs() {
        TestDevice admin = registerFirm("Audit Firm 4", uniqueEmail("audit4"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("audit4m"), "MEMBER");
        assertThat(member.get("/api/audit-logs").status()).isEqualTo(403);
    }
}

package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Archive and restore of clients and cases (instead of deleting them). */
class ArchivingTest extends IntegrationTestBase {

    @Test
    void archivingAClientArchivesItsCasesAndRestoringBringsThemBack() {
        TestDevice admin = registerFirm("Archive Firm", uniqueEmail("arch"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("archm"), "MEMBER");
        long type = createCaseType(admin, "Advice");
        long client = createClient(member, "Old Client", "Co");
        long open = createCase(member, client, type, "Open matter");
        long closedOnPurpose = createCase(member, client, type, "Closed matter");
        assertThat(member.post("/api/cases/" + closedOnPurpose + "/archive", Map.of()).status()).isEqualTo(200);

        // Members may archive clients.
        JsonNode archived = member.post("/api/clients/" + client + "/archive", Map.of()).json();
        assertThat(archived.get("archived").asBoolean()).isTrue();

        // Hidden from default lists, visible in the archived view.
        assertThat(member.get("/api/clients").json().get("totalItems").asLong()).isZero();
        assertThat(member.get("/api/clients?archived=true").json().get("totalItems").asLong()).isEqualTo(1);
        assertThat(member.get("/api/clients?archived=all").json().get("totalItems").asLong()).isEqualTo(1);
        assertThat(member.get("/api/cases").json().get("totalItems").asLong()).isZero();
        assertThat(member.get("/api/cases?archived=true").json().get("totalItems").asLong()).isEqualTo(2);
        // Still readable directly.
        assertThat(member.get("/api/clients/" + client).status()).isEqualTo(200);

        // Archived records are read-only.
        Map<String, Object> update = new HashMap<>(clientBody("Renamed", "Co"));
        update.put("version", archived.get("version").asLong());
        assertThat(member.put("/api/clients/" + client, update).status()).isEqualTo(409);
        assertThat(member.post("/api/clients/" + client + "/notes", Map.of("body", "x")).status()).isEqualTo(409);
        assertThat(postCase(member, client, type, "New").status()).isEqualTo(409);
        assertThat(member.post("/api/cases/" + open + "/notes", Map.of("body", "x")).status()).isEqualTo(409);
        assertThat(member.post("/api/cases/" + open + "/status", Map.of("status", "COMPLETED")).status()).isEqualTo(409);
        // A case cannot be restored while its client is archived.
        assertThat(member.post("/api/cases/" + open + "/restore", Map.of()).status()).isEqualTo(409);

        // The case history explains why it was archived.
        assertThat(member.get("/api/cases/" + open + "/history").json().get(0).get("details").asString())
                .contains("client Old Client was archived");

        // Restoring the client restores only the cases that were archived with it.
        assertThat(member.post("/api/clients/" + client + "/restore", Map.of()).json().get("archived").asBoolean())
                .isFalse();
        assertThat(member.get("/api/cases/" + open).json().get("archived").asBoolean()).isFalse();
        assertThat(member.get("/api/cases/" + closedOnPurpose).json().get("archived").asBoolean()).isTrue();
        assertThat(member.post("/api/cases/" + closedOnPurpose + "/restore", Map.of()).status()).isEqualTo(200);

        // Audit log has the archive and restore actions.
        JsonNode audit = admin.get("/api/audit-logs?entityType=CLIENT&entityId=" + client).json().get("items");
        assertThat(audit.get(0).get("action").asString()).isEqualTo("CLIENT_RESTORED");
        assertThat(audit.get(1).get("action").asString()).isEqualTo("CLIENT_ARCHIVED");
    }

    @Test
    void clientsWithCasesOrPortalLoginsMustBeArchivedNotDeleted() {
        TestDevice admin = registerFirm("Delete Firm", uniqueEmail("del"));
        long type = createCaseType(admin, "Advice");
        long withCase = createClient(admin, "Has Case", "Co");
        createCase(admin, withCase, type, "Matter");
        long withLogin = createClient(admin, "Has Login", "Co");
        invitePortalUser(admin, withLogin, uniqueEmail("dellogin"));
        long withPendingInvite = createClient(admin, "Has Invite", "Co");
        admin.post("/api/clients/" + withPendingInvite + "/portal-invitations", Map.of("email", uniqueEmail("pend")));

        assertThat(admin.delete("/api/clients/" + withCase).status()).isEqualTo(409);
        assertThat(admin.delete("/api/clients/" + withLogin).status()).isEqualTo(409);
        assertThat(admin.delete("/api/clients/" + withPendingInvite).status()).isEqualTo(204);
    }

    @Test
    void archivingTwiceOrRestoringSomethingActiveIsAConflict() {
        TestDevice admin = registerFirm("Twice Firm", uniqueEmail("twice"));
        long client = createClient(admin, "Twice", "Co");
        assertThat(admin.post("/api/clients/" + client + "/restore", Map.of()).status()).isEqualTo(409);
        assertThat(admin.post("/api/clients/" + client + "/archive", Map.of()).status()).isEqualTo(200);
        assertThat(admin.post("/api/clients/" + client + "/archive", Map.of()).status()).isEqualTo(409);
    }
}

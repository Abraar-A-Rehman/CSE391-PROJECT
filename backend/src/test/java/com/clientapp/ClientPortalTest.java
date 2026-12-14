package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Client portal: a CLIENT login sees only its own client's cases, progress and client-visible history. */
class ClientPortalTest extends IntegrationTestBase {

    @Test
    void clientSeesOnlyOwnCasesAndOnlyClientVisibleHistory() {
        TestDevice admin = registerFirm("Portal Firm", uniqueEmail("portal"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("portalm"), "MEMBER");
        long type = createCaseType(admin, "Tax return");
        long mine = createClient(admin, "Mine", "Co");
        long other = createClient(admin, "Other", "Co");
        long myCase = createCase(admin, mine, type, "My return");
        long myArchived = createCase(admin, mine, type, "Old return");
        admin.post("/api/cases/" + myArchived + "/archive", Map.of());
        long otherCase = createCase(admin, other, type, "Their return");

        // A Member (not only an Admin) can invite the client's contact.
        String email = uniqueEmail("contact");
        TestDevice portal = invitePortalUser(member, mine, email);
        JsonNode me = portal.get("/api/auth/me").json();
        assertThat(me.get("role").asString()).isEqualTo("CLIENT");
        assertThat(me.get("client").get("id").asLong()).isEqualTo(mine);
        assertThat(admin.get("/api/clients/" + mine + "/portal-users").json().get(0).get("email").asString())
                .isEqualTo(email);

        admin.post("/api/cases/" + myCase + "/status", Map.of("status", "IN_PROGRESS"));
        admin.post("/api/cases/" + myCase + "/notes", Map.of("body", "Internal: fee estimate 900"));
        admin.post("/api/cases/" + myCase + "/notes", Map.of("body", "Please send receipts", "visibleToClient", true));

        JsonNode list = portal.get("/api/portal/cases").json();
        assertThat(list.size()).isEqualTo(1);
        assertThat(list.get(0).get("title").asString()).isEqualTo("My return");
        assertThat(list.get(0).get("progress").asInt()).isEqualTo(50);
        assertThat(list.get(0).get("statusLabel").asString()).isEqualTo("In progress");

        TestDevice.Response detail = portal.get("/api/portal/cases/" + myCase);
        assertThat(detail.status()).isEqualTo(200);
        assertThat(detail.body()).doesNotContain("fee estimate").doesNotContain("visibleToClient")
                .doesNotContain("\"version\"");
        List<String> types = new java.util.ArrayList<>();
        detail.json().get("history").forEach(e -> types.add(e.get("type").asString()));
        assertThat(types).containsExactly("NOTE", "STATUS_CHANGED", "CREATED");

        // Another client's case and an archived case look like they do not exist.
        assertThat(portal.get("/api/portal/cases/" + otherCase).status()).isEqualTo(404);
        assertThat(portal.get("/api/portal/cases/" + myArchived).status()).isEqualTo(404);
    }

    @Test
    void clientLoginsCannotReachAnyStaffEndpoint() {
        TestDevice admin = registerFirm("Locked Firm", uniqueEmail("locked"));
        long type = createCaseType(admin, "Advice");
        long client = createClient(admin, "Locked", "Co");
        long caseId = createCase(admin, client, type, "Matter");
        TestDevice portal = invitePortalUser(admin, client, uniqueEmail("lockedp"));

        for (String path : List.of("/api/clients", "/api/clients/" + client, "/api/clients/" + client + "/notes",
                "/api/clients/tags", "/api/cases", "/api/cases/" + caseId, "/api/cases/" + caseId + "/history",
                "/api/cases/assignees", "/api/case-types", "/api/users", "/api/audit-logs", "/api/invitations")) {
            assertThat(portal.get(path).status()).as(path).isEqualTo(403);
        }
        assertThat(portal.post("/api/clients", clientBody("X", "Y")).status()).isEqualTo(403);
        assertThat(portal.post("/api/cases", Map.of("clientId", client, "caseTypeId", type, "title", "X")).status())
                .isEqualTo(403);
        assertThat(portal.post("/api/cases/" + caseId + "/notes", Map.of("body", "x")).status()).isEqualTo(403);
        assertThat(portal.post("/api/clients/" + client + "/portal-invitations", Map.of("email", uniqueEmail("x")))
                .status()).isEqualTo(403);
        assertThat(portal.post("/api/invitations", Map.of("email", uniqueEmail("x"), "role", "ADMIN")).status())
                .isEqualTo(403);

        // Their own session endpoints still work.
        assertThat(portal.get("/api/auth/me").status()).isEqualTo(200);
        assertThat(portal.get("/api/auth/sessions").status()).isEqualTo(200);

        // And staff cannot use the portal endpoints.
        assertThat(admin.get("/api/portal/cases").status()).isEqualTo(403);
    }

    @Test
    void clientRoleCanOnlyBeGrantedThroughAClientInvitation() {
        TestDevice admin = registerFirm("Role Firm", uniqueEmail("role"));
        long client = createClient(admin, "Role Client", "Co");
        assertThat(admin.post("/api/invitations", Map.of("email", uniqueEmail("c"), "role", "CLIENT")).status())
                .isEqualTo(400);

        TestDevice member = inviteAndAccept(admin, uniqueEmail("rolem"), "MEMBER");
        long memberId = member.get("/api/auth/me").json().get("id").asLong();
        assertThat(admin.patch("/api/users/" + memberId + "/role", Map.of("role", "CLIENT")).status()).isEqualTo(400);

        TestDevice portal = invitePortalUser(admin, client, uniqueEmail("rolep"));
        long portalId = portal.get("/api/auth/me").json().get("id").asLong();
        assertThat(admin.patch("/api/users/" + portalId + "/role", Map.of("role", "ADMIN")).status()).isEqualTo(400);

        // Admin can disable a portal login, which ends its sessions.
        assertThat(admin.patch("/api/users/" + portalId + "/status", Map.of("enabled", false)).status()).isEqualTo(200);
        assertThat(portal.get("/api/portal/cases").status()).isEqualTo(401);

        // Archived clients cannot get new portal invitations.
        admin.post("/api/clients/" + client + "/archive", Map.of());
        assertThat(admin.post("/api/clients/" + client + "/portal-invitations", Map.of("email", uniqueEmail("late")))
                .status()).isEqualTo(409);
    }
}

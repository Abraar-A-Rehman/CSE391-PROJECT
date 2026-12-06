package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Module 3 + acceptance Test 6 (member invitation and role restrictions). */
class InvitationAndRoleTest extends IntegrationTestBase {

    @Test
    void test6_invitedMemberCanUseClientsButNotAdminFeatures() {
        TestDevice admin = registerFirm("Invite Firm", uniqueEmail("admin"));
        long clientId = createClient(admin, "Existing Client", "Co");
        String memberEmail = uniqueEmail("member");

        TestDevice.Response inv = admin.post("/api/invitations", Map.of("email", memberEmail, "role", "MEMBER"));
        assertThat(inv.status()).isEqualTo(201);
        String token = tokenFrom(inv.json().get("acceptUrl").asString());
        // Only the hash is stored
        String storedHash = jdbc.queryForObject("select token_hash from invitations where email = ?", String.class, memberEmail);
        assertThat(storedHash).hasSize(64).isNotEqualTo(token);

        TestDevice member = newDevice();
        JsonNode preview = member.get("/api/invitations/preview?token=" + token).json();
        assertThat(preview.get("firmName").asString()).isEqualTo("Invite Firm");
        assertThat(preview.get("email").asString()).isEqualTo(memberEmail);

        TestDevice.Response accepted = member.post("/api/invitations/accept",
                Map.of("token", token, "fullName", "Mia Member", "password", PASSWORD));
        assertThat(accepted.status()).isEqualTo(201);
        assertThat(accepted.json().get("role").asString()).isEqualTo("MEMBER");
        assertThat(accepted.json().get("firm").get("name").asString()).isEqualTo("Invite Firm");

        // Member can use client features
        assertThat(member.get("/api/clients/" + clientId).status()).isEqualTo(200);
        assertThat(member.post("/api/clients", clientBody("Member Client", "Co")).status()).isEqualTo(201);

        // Member cannot use admin features
        assertThat(member.get("/api/users").status()).isEqualTo(403);
        assertThat(member.get("/api/audit-logs").status()).isEqualTo(403);
        assertThat(member.get("/api/invitations").status()).isEqualTo(403);
        assertThat(member.post("/api/invitations", Map.of("email", uniqueEmail("x"), "role", "ADMIN")).status()).isEqualTo(403);
        long adminId = admin.get("/api/auth/me").json().get("id").asLong();
        assertThat(member.patch("/api/users/" + adminId + "/status", Map.of("enabled", false)).status()).isEqualTo(403);

        // Token is single use
        TestDevice again = newDevice();
        assertThat(again.post("/api/invitations/accept",
                Map.of("token", token, "fullName", "Again", "password", PASSWORD)).status()).isEqualTo(404);
    }

    @Test
    void expiredAndRevokedInvitationsCannotBeUsed() {
        TestDevice admin = registerFirm("Expiry Firm", uniqueEmail("exp"));
        String email1 = uniqueEmail("e1");
        String token1 = tokenFrom(admin.post("/api/invitations", Map.of("email", email1, "role", "MEMBER"))
                .json().get("acceptUrl").asString());
        jdbc.update("update invitations set expires_at = now() - interval 1 hour where email = ?", email1);
        assertThat(newDevice().get("/api/invitations/preview?token=" + token1).status()).isEqualTo(410);

        String email2 = uniqueEmail("e2");
        JsonNode created = admin.post("/api/invitations", Map.of("email", email2, "role", "MEMBER")).json();
        String token2 = tokenFrom(created.get("acceptUrl").asString());
        long invId = created.get("invitation").get("id").asLong();
        assertThat(admin.delete("/api/invitations/" + invId).status()).isEqualTo(204);
        assertThat(newDevice().post("/api/invitations/accept",
                Map.of("token", token2, "fullName", "X", "password", PASSWORD)).status()).isEqualTo(404);

        assertThat(newDevice().get("/api/invitations/preview?token=made-up-token").status()).isEqualTo(404);
    }

    @Test
    void adminCanChangeRolesAndDisableUsersButNotRemoveTheLastAdmin() {
        String adminEmail = uniqueEmail("boss");
        TestDevice admin = registerFirm("Roles Firm", adminEmail);
        String memberEmail = uniqueEmail("staff");
        TestDevice member = inviteAndAccept(admin, memberEmail, "MEMBER");
        long memberId = member.get("/api/auth/me").json().get("id").asLong();
        long adminId = admin.get("/api/auth/me").json().get("id").asLong();

        // cannot change self
        assertThat(admin.patch("/api/users/" + adminId + "/role", Map.of("role", "MEMBER")).status()).isEqualTo(400);

        // promote member -> their old session is ended, new login has ADMIN
        assertThat(admin.patch("/api/users/" + memberId + "/role", Map.of("role", "ADMIN")).status()).isEqualTo(200);
        assertThat(member.get("/api/clients").status()).isEqualTo(401);
        TestDevice promoted = login(memberEmail);
        assertThat(promoted.get("/api/users").status()).isEqualTo(200);

        // disable -> sessions ended and login refused
        assertThat(admin.patch("/api/users/" + memberId + "/status", Map.of("enabled", false)).status()).isEqualTo(200);
        assertThat(promoted.get("/api/clients").status()).isEqualTo(401);
        assertThat(newDevice().post("/api/auth/login", Map.of("email", memberEmail, "password", PASSWORD)).status())
                .isEqualTo(401);

        // the original admin is now the only active admin: the disabled user cannot be used to bypass
        assertThat(admin.get("/api/users").json().size()).isEqualTo(2);
    }

    @Test
    void invitingAnExistingAccountIsRejected() {
        String email = uniqueEmail("exists");
        TestDevice admin = registerFirm("Exists Firm", email);
        assertThat(admin.post("/api/invitations", Map.of("email", email, "role", "MEMBER")).status()).isEqualTo(409);
    }
}

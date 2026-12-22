package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** The dashboard summary: correct numbers, and only the caller's own firm is counted. */
class DashboardTest extends IntegrationTestBase {

    @Test
    void summaryCountsOnlyTheCallersFirm() {
        TestDevice harbour = registerFirm("Harbour", uniqueEmail("harbour"));
        long smith = createClient(harbour, "John Smith", "Smith Co");
        Map<String, Object> lead = clientBody("Mary Wong", "Opera");
        lead.put("status", "LEAD");
        lead.put("tags", List.of("vip", "prospect"));
        assertThat(harbour.post("/api/clients", lead).status()).isEqualTo(201);
        harbour.post("/api/clients/" + smith + "/notes", Map.of("body", "Called about\n  BAS lodgement."));

        // A second firm with its own data that must not leak into Harbour's numbers.
        TestDevice bondi = registerFirm("Bondi", uniqueEmail("bondi"));
        long secret = createClient(bondi, "Secret Client", "Hidden Pty");
        bondi.post("/api/clients/" + secret + "/notes", Map.of("body", "Confidential note"));
        Map<String, Object> inactive = clientBody("Old Client", "Gone");
        inactive.put("status", "INACTIVE");
        bondi.post("/api/clients", inactive);

        TestDevice.Response res = harbour.get("/api/dashboard");
        assertThat(res.status()).as(res.body()).isEqualTo(200);
        JsonNode d = res.json();
        assertThat(d.get("totalClients").asLong()).isEqualTo(2);
        assertThat(d.get("byStatus").get("ACTIVE").asLong()).isEqualTo(1);
        assertThat(d.get("byStatus").get("LEAD").asLong()).isEqualTo(1);
        assertThat(d.get("byStatus").get("INACTIVE").asLong()).isZero();
        assertThat(d.get("newClientsLast30Days").asLong()).isEqualTo(2);
        assertThat(d.get("notesLast30Days").asLong()).isEqualTo(1);

        JsonNode weeks = d.get("newClientsByWeek");
        assertThat(weeks.size()).isEqualTo(8);
        assertThat(weeks.get(7).get("count").asLong()).isEqualTo(2);

        JsonNode tags = d.get("topTags");
        assertThat(tags.get(0).get("tag").asString()).isEqualTo("vip");
        assertThat(tags.get(0).get("count").asLong()).isEqualTo(2);

        assertThat(d.get("recentClients").size()).isEqualTo(2);
        JsonNode note = d.get("recentNotes").get(0);
        assertThat(d.get("recentNotes").size()).isEqualTo(1);
        assertThat(note.get("clientName").asString()).isEqualTo("John Smith");
        assertThat(note.get("excerpt").asString()).isEqualTo("Called about BAS lodgement.");
        assertThat(note.get("authorName").asString()).isEqualTo("Harbour Admin");

        assertThat(res.body()).doesNotContain("Secret Client").doesNotContain("Confidential").doesNotContain("Old Client");

        JsonNode bondiView = bondi.get("/api/dashboard").json();
        assertThat(bondiView.get("totalClients").asLong()).isEqualTo(2);
        assertThat(bondiView.get("byStatus").get("INACTIVE").asLong()).isEqualTo(1);
        assertThat(bondiView.toString()).doesNotContain("John Smith");
    }

    @Test
    void membersCanSeeTheDashboardButAnonymousUsersCannot() {
        TestDevice admin = registerFirm("Member Firm", uniqueEmail("admin"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("member"), "MEMBER");
        assertThat(member.get("/api/dashboard").status()).isEqualTo(200);
        assertThat(newDevice().get("/api/dashboard").status()).isEqualTo(401);
    }

    @Test
    void emptyFirmGetsZeros() {
        TestDevice admin = registerFirm("Empty Firm", uniqueEmail("empty"));
        JsonNode d = admin.get("/api/dashboard").json();
        assertThat(d.get("totalClients").asLong()).isZero();
        assertThat(d.get("newClientsByWeek").size()).isEqualTo(8);
        assertThat(d.get("topTags").size()).isZero();
        assertThat(d.get("recentNotes").size()).isZero();
    }

    @Test
    void archivedClientsAreLeftOutAndClientLoginsAreBlocked() {
        TestDevice admin = registerFirm("Archive Firm", uniqueEmail("archive"));
        long kept = createClient(admin, "Kept Client", "Co");
        long gone = createClient(admin, "Archived Client", "Co");
        admin.post("/api/clients/" + gone + "/notes", Map.of("body", "Old note"));
        TestDevice portal = invitePortalUser(admin, kept, uniqueEmail("portal"));
        assertThat(admin.post("/api/clients/" + gone + "/archive", Map.of()).status()).isEqualTo(200);

        JsonNode d = admin.get("/api/dashboard").json();
        assertThat(d.get("totalClients").asLong()).isEqualTo(1);
        assertThat(d.get("newClientsLast30Days").asLong()).isEqualTo(1);
        assertThat(d.get("notesLast30Days").asLong()).isZero();
        assertThat(d.toString()).doesNotContain("Archived Client").doesNotContain("Old note");

        assertThat(portal.get("/api/dashboard").status()).isEqualTo(403);
    }
}

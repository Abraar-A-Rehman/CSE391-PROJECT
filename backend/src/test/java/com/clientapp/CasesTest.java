package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Cases, case types, unique case references, progress and case history. */
class CasesTest extends IntegrationTestBase {

    private static String year() {
        return String.valueOf(Year.now(ZoneOffset.UTC).getValue());
    }

    @Test
    void adminsManageCaseTypesAndMembersCanOnlyReadThem() {
        TestDevice admin = registerFirm("Types Firm", uniqueEmail("types"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("typesm"), "MEMBER");

        long tax = createCaseType(admin, "Tax return");
        assertThat(admin.post("/api/case-types", Map.of("name", "tax RETURN")).status()).isEqualTo(409);
        assertThat(member.post("/api/case-types", Map.of("name", "Litigation")).status()).isEqualTo(403);
        assertThat(member.put("/api/case-types/" + tax, Map.of("name", "Renamed")).status()).isEqualTo(403);
        assertThat(member.delete("/api/case-types/" + tax).status()).isEqualTo(403);
        assertThat(member.get("/api/case-types").json().get(0).get("name").asString()).isEqualTo("Tax return");

        // A type in use cannot be deleted, only deactivated; inactive types cannot be used for new cases.
        long client = createClient(admin, "Type User", "Co");
        createCase(admin, client, tax, "First return");
        assertThat(admin.delete("/api/case-types/" + tax).status()).isEqualTo(409);
        assertThat(admin.put("/api/case-types/" + tax, Map.of("name", "Tax return", "active", false)).status())
                .isEqualTo(200);
        assertThat(postCase(admin, client, tax, "Second return").status()).isEqualTo(400);

        long unused = createCaseType(admin, "Unused");
        assertThat(admin.delete("/api/case-types/" + unused).status()).isEqualTo(204);
    }

    @Test
    void casesGetUniqueReadableReferencesPerFirmAndBelongToOneClient() {
        TestDevice firmA = registerFirm("Ref Firm A", uniqueEmail("refa"));
        TestDevice firmB = registerFirm("Ref Firm B", uniqueEmail("refb"));
        long typeA = createCaseType(firmA, "Advice");
        long typeB = createCaseType(firmB, "Advice");
        long smith = createClient(firmA, "Smith", "Co");
        long jones = createClient(firmA, "Jones", "Co");
        long other = createClient(firmB, "Other", "Co");

        TestDevice.Response first = postCase(firmA, smith, typeA, "First");
        assertThat(first.status()).isEqualTo(201);
        JsonNode c1 = first.json();
        JsonNode c2 = postCase(firmA, jones, typeA, "Second").json();
        JsonNode b1 = postCase(firmB, other, typeB, "Other firm").json();

        assertThat(c1.get("reference").asString()).isEqualTo("CASE-" + year() + "-0001");
        assertThat(c2.get("reference").asString()).isEqualTo("CASE-" + year() + "-0002");
        // Numbering is per firm.
        assertThat(b1.get("reference").asString()).isEqualTo("CASE-" + year() + "-0001");

        // The case shows its client, and the client's cases can be listed.
        assertThat(c1.get("client").get("id").asLong()).isEqualTo(smith);
        assertThat(c1.get("client").get("name").asString()).isEqualTo("Smith");
        assertThat(c1.get("status").asString()).isEqualTo("OPEN");
        assertThat(c1.get("progress").asInt()).isEqualTo(25);
        JsonNode smithCases = firmA.get("/api/cases?clientId=" + smith).json();
        assertThat(smithCases.get("totalItems").asLong()).isEqualTo(1);
        assertThat(firmA.get("/api/cases?q=case-" + year() + "-0002").json().get("items").get(0).get("title").asString())
                .isEqualTo("Second");
        assertThat(firmA.get("/api/cases?q=jones").json().get("totalItems").asLong()).isEqualTo(1);

        // Reference and client cannot be set or changed by the request.
        Map<String, Object> planted = new HashMap<>(Map.of("clientId", smith, "caseTypeId", typeA, "title", "Planted"));
        planted.put("reference", "CASE-1999-9999");
        assertThat(firmA.post("/api/cases", planted).json().get("reference").asString())
                .isEqualTo("CASE-" + year() + "-0003");
    }

    @Test
    void concurrentCaseCreationNeverReusesAReference() throws Exception {
        TestDevice admin = registerFirm("Busy Firm", uniqueEmail("busy"));
        long type = createCaseType(admin, "Advice");
        long client = createClient(admin, "Busy Client", "Co");

        List<Callable<String>> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            int n = i;
            tasks.add(() -> postCase(admin, client, type, "Parallel " + n).json().get("reference").asString());
        }
        Set<String> references = new HashSet<>();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            for (Future<String> f : pool.invokeAll(tasks)) {
                references.add(f.get());
            }
        } finally {
            pool.shutdown();
        }
        assertThat(references).hasSize(8);
    }

    @Test
    void historyRecordsWhoChangedWhatAndProgressFollowsTheStatus() {
        TestDevice admin = registerFirm("History Firm", uniqueEmail("hist"));
        TestDevice member = inviteAndAccept(admin, uniqueEmail("histm"), "MEMBER");
        long memberId = member.get("/api/auth/me").json().get("id").asLong();
        long type = createCaseType(admin, "Tax return");
        long client = createClient(admin, "History Client", "Co");

        Map<String, Object> create = new HashMap<>(Map.of("clientId", client, "caseTypeId", type, "title", "Return",
                "assignedToId", memberId, "dueDate", "2030-06-30"));
        JsonNode created = admin.post("/api/cases", create).json();
        long caseId = created.get("id").asLong();
        assertThat(created.get("assignedTo").get("id").asLong()).isEqualTo(memberId);

        // Member moves the case on and edits it.
        JsonNode moved = member.post("/api/cases/" + caseId + "/status", Map.of("status", "IN_PROGRESS")).json();
        assertThat(moved.get("progress").asInt()).isEqualTo(50);
        Map<String, Object> update = new HashMap<>(Map.of("caseTypeId", type, "title", "Return 2030",
                "status", "AWAITING_CLIENT", "version", moved.get("version").asLong()));
        TestDevice.Response updated = member.put("/api/cases/" + caseId, update);
        assertThat(updated.status()).as(updated.body()).isEqualTo(200);
        assertThat(updated.json().get("progress").asInt()).isEqualTo(75);
        assertThat(updated.json().get("assignedTo").isNull()).isTrue();

        // Stale version is rejected.
        assertThat(member.put("/api/cases/" + caseId, update).status()).isEqualTo(409);

        assertThat(member.post("/api/cases/" + caseId + "/notes", Map.of("body", "Internal only")).status()).isEqualTo(201);
        assertThat(member.post("/api/cases/" + caseId + "/notes",
                Map.of("body", "Please send your receipts", "visibleToClient", true)).status()).isEqualTo(201);

        JsonNode history = admin.get("/api/cases/" + caseId + "/history").json();
        List<String> types = new ArrayList<>();
        history.forEach(e -> types.add(e.get("type").asString()));
        // Newest first.
        assertThat(types).containsExactly("NOTE", "NOTE", "UPDATED", "ASSIGNED", "STATUS_CHANGED", "STATUS_CHANGED",
                "ASSIGNED", "CREATED");
        assertThat(history.get(0).get("visibleToClient").asBoolean()).isTrue();
        assertThat(history.get(1).get("visibleToClient").asBoolean()).isFalse();
        assertThat(history.get(4).get("details").asString()).isEqualTo("Status changed from In progress to Awaiting client");
        assertThat(history.get(4).get("actorName").asString()).startsWith("Member ");
        assertThat(history.get(2).get("details").asString()).contains("title", "due date");

        // The firm's audit log records case changes too.
        JsonNode audit = admin.get("/api/audit-logs?entityType=CASE&entityId=" + caseId).json();
        assertThat(audit.get("totalItems").asLong()).isEqualTo(3);

        // History cannot be edited or deleted through the API.
        long eventId = history.get(0).get("id").asLong();
        assertThat(admin.delete("/api/cases/" + caseId + "/history/" + eventId).status()).isIn(404, 405);
        assertThat(admin.put("/api/cases/" + caseId + "/history/" + eventId, Map.of("details", "x")).status())
                .isIn(404, 405);
        // Cases are archived, not deleted.
        assertThat(admin.delete("/api/cases/" + caseId).status()).isIn(404, 405);
    }

    @Test
    void casesCanOnlyBeAssignedToActiveStaff() {
        TestDevice admin = registerFirm("Assign Firm", uniqueEmail("assign"));
        long type = createCaseType(admin, "Advice");
        long client = createClient(admin, "Assign Client", "Co");
        TestDevice portal = invitePortalUser(admin, client, uniqueEmail("assignp"));
        long portalUserId = portal.get("/api/auth/me").json().get("id").asLong();

        Map<String, Object> body = new HashMap<>(Map.of("clientId", client, "caseTypeId", type, "title", "X",
                "assignedToId", portalUserId));
        assertThat(admin.post("/api/cases", body).status()).isEqualTo(400);

        JsonNode assignees = admin.get("/api/cases/assignees").json();
        assertThat(assignees.size()).isEqualTo(1);
    }
}

package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.clientapp.entity.Client;
import com.clientapp.repository.ClientRepository;
import com.clientapp.security.TenantContext;
import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Acceptance Test 7 (mandatory): Firm A must never read or change Firm B's data.
 * Checked at three levels: the HTTP API, the Hibernate tenant filter, and MySQL constraints.
 */
class TenantIsolationTest extends IntegrationTestBase {

    @Autowired
    ClientRepository clientRepository;

    @Autowired
    TransactionTemplate tx;

    @Test
    void test7_firmACannotAccessFirmBRecordsThroughTheApi() {
        TestDevice firmA = registerFirm("Firm A", uniqueEmail("a"));
        TestDevice firmB = registerFirm("Firm B", uniqueEmail("b"));
        long bClient = createClient(firmB, "Secret Client", "B Corp");
        long bNote = firmB.post("/api/clients/" + bClient + "/notes", Map.of("body", "confidential")).json().get("id").asLong();
        String bMemberEmail = uniqueEmail("bm");
        TestDevice bMember = inviteAndAccept(firmB, bMemberEmail, "MEMBER");
        long bMemberId = bMember.get("/api/auth/me").json().get("id").asLong();
        long bInvitation = firmB.post("/api/invitations", Map.of("email", uniqueEmail("pending"), "role", "MEMBER"))
                .json().get("invitation").get("id").asLong();

        // Read attempts: 404, same as a record that does not exist
        assertThat(firmA.get("/api/clients/" + bClient).status()).isEqualTo(404);
        assertThat(firmA.get("/api/clients/" + bClient + "/notes").status()).isEqualTo(404);

        // Write attempts
        Map<String, Object> update = new HashMap<>(clientBody("Hijacked", "A Corp"));
        update.put("version", 0);
        assertThat(firmA.put("/api/clients/" + bClient, update).status()).isEqualTo(404);
        assertThat(firmA.delete("/api/clients/" + bClient).status()).isEqualTo(404);
        assertThat(firmA.post("/api/clients/" + bClient + "/notes", Map.of("body", "injected")).status()).isEqualTo(404);
        assertThat(firmA.delete("/api/clients/" + bClient + "/notes/" + bNote).status()).isEqualTo(404);
        assertThat(firmA.patch("/api/users/" + bMemberId + "/role", Map.of("role", "ADMIN")).status()).isEqualTo(404);
        assertThat(firmA.patch("/api/users/" + bMemberId + "/status", Map.of("enabled", false)).status()).isEqualTo(404);
        assertThat(firmA.delete("/api/invitations/" + bInvitation).status()).isEqualTo(404);

        // Lists and search never include the other firm
        assertThat(firmA.get("/api/clients?q=secret").json().get("totalItems").asLong()).isZero();
        assertThat(firmA.get("/api/clients").json().get("totalItems").asLong()).isZero();
        assertThat(firmA.get("/api/clients/tags").json().size()).isZero();
        assertThat(firmA.get("/api/users").body()).doesNotContain(bMemberEmail);
        assertThat(firmA.get("/api/invitations").json().size()).isZero();
        assertThat(firmA.get("/api/audit-logs").json().get("totalItems").asLong()).isZero();
        assertThat(firmA.get("/api/audit-logs?entityId=" + bClient).json().get("totalItems").asLong()).isZero();

        // Firm B's data is untouched
        assertThat(firmB.get("/api/clients/" + bClient).json().get("name").asString()).isEqualTo("Secret Client");
        assertThat(firmB.get("/api/clients/" + bClient + "/notes").json().size()).isEqualTo(1);
        assertThat(bMember.get("/api/clients").status()).isEqualTo(200);
    }

    @Test
    void tenantIdInRequestBodyOrQueryIsIgnored() {
        TestDevice firmA = registerFirm("Firm A2", uniqueEmail("a2"));
        TestDevice firmB = registerFirm("Firm B2", uniqueEmail("b2"));
        long firmBId = firmB.get("/api/auth/me").json().get("firm").get("id").asLong();
        long firmAId = firmA.get("/api/auth/me").json().get("firm").get("id").asLong();

        Map<String, Object> body = new HashMap<>(clientBody("Planted", "Co"));
        body.put("firmId", firmBId);
        body.put("firm_id", firmBId);
        long id = firmA.post("/api/clients?firmId=" + firmBId, body).json().get("id").asLong();

        Long storedFirm = jdbc.queryForObject("select firm_id from clients where id = ?", Long.class, id);
        assertThat(storedFirm).isEqualTo(firmAId);
        assertThat(firmB.get("/api/clients?firmId=" + firmAId).json().get("totalItems").asLong()).isZero();
    }

    @Test
    void hibernateTenantFilterHidesOtherFirmsEvenWithoutExplicitFirmCondition() {
        TestDevice firmA = registerFirm("Filter A", uniqueEmail("fa"));
        TestDevice firmB = registerFirm("Filter B", uniqueEmail("fb"));
        long aFirmId = firmA.get("/api/auth/me").json().get("firm").get("id").asLong();
        long bClient = createClient(firmB, "B Only", "Co");

        TenantContext.set(aFirmId);
        try {
            // findById / findAll have no firm condition in code: Hibernate's @TenantId filter must add it.
            Boolean found = tx.execute(s -> clientRepository.findById(bClient).isPresent());
            List<Client> all = tx.execute(s -> clientRepository.findAll());
            assertThat(found).isFalse();
            assertThat(all).isEmpty();
        } finally {
            TenantContext.clear();
        }

        // Positive control: the owning firm does see it, so the check above is meaningful.
        long bFirmId = firmB.get("/api/auth/me").json().get("firm").get("id").asLong();
        TenantContext.set(bFirmId);
        try {
            Boolean visibleToOwner = tx.execute(s -> clientRepository.findById(bClient).isPresent());
            assertThat(visibleToOwner).isTrue();
        } finally {
            TenantContext.clear();
        }
    }

    @Test
    void databaseRejectsCrossTenantNoteEvenIfApplicationCodeHadABug() {
        TestDevice firmA = registerFirm("DB A", uniqueEmail("da"));
        TestDevice firmB = registerFirm("DB B", uniqueEmail("db"));
        long aFirmId = firmA.get("/api/auth/me").json().get("firm").get("id").asLong();
        long aUserId = firmA.get("/api/auth/me").json().get("id").asLong();
        long bClient = createClient(firmB, "B Client", "Co");

        // A note that claims Firm A but points at Firm B's client violates the composite FK.
        assertThatThrownBy(() -> jdbc.update(
                "insert into client_notes (firm_id, client_id, author_id, body, created_at) values (?, ?, ?, 'x', now())",
                aFirmId, bClient, aUserId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void firmACannotReadOrChangeFirmBCasesCaseTypesOrHistory() {
        TestDevice firmA = registerFirm("Case A", uniqueEmail("ca"));
        TestDevice firmB = registerFirm("Case B", uniqueEmail("cb"));
        long aType = createCaseType(firmA, "A type");
        long aClient = createClient(firmA, "A client", "Co");
        long bType = createCaseType(firmB, "B type");
        long bClient = createClient(firmB, "B client", "Co");
        long bCase = createCase(firmB, bClient, bType, "B secret matter");
        long bAdminId = firmB.get("/api/auth/me").json().get("id").asLong();

        // Reads: 404, like ids that do not exist
        assertThat(firmA.get("/api/cases/" + bCase).status()).isEqualTo(404);
        assertThat(firmA.get("/api/cases/" + bCase + "/history").status()).isEqualTo(404);
        assertThat(firmA.get("/api/clients/" + bClient + "/portal-users").status()).isEqualTo(404);

        // Writes on Firm B's records
        Map<String, Object> update = new HashMap<>(Map.of("caseTypeId", aType, "title", "Hijacked", "status", "OPEN",
                "version", 0));
        assertThat(firmA.put("/api/cases/" + bCase, update).status()).isEqualTo(404);
        assertThat(firmA.post("/api/cases/" + bCase + "/status", Map.of("status", "COMPLETED")).status()).isEqualTo(404);
        assertThat(firmA.post("/api/cases/" + bCase + "/notes", Map.of("body", "x")).status()).isEqualTo(404);
        assertThat(firmA.post("/api/cases/" + bCase + "/archive", Map.of()).status()).isEqualTo(404);
        assertThat(firmA.post("/api/cases/" + bCase + "/restore", Map.of()).status()).isEqualTo(404);
        assertThat(firmA.post("/api/clients/" + bClient + "/archive", Map.of()).status()).isEqualTo(404);
        assertThat(firmA.post("/api/clients/" + bClient + "/restore", Map.of()).status()).isEqualTo(404);
        assertThat(firmA.put("/api/case-types/" + bType, Map.of("name", "Hijacked")).status()).isEqualTo(404);
        assertThat(firmA.delete("/api/case-types/" + bType).status()).isEqualTo(404);
        assertThat(firmA.post("/api/clients/" + bClient + "/portal-invitations", Map.of("email", uniqueEmail("x")))
                .status()).isEqualTo(404);

        // Firm B ids used inside Firm A's own requests
        assertThat(postCase(firmA, bClient, aType, "Wrong client").status()).isEqualTo(404);
        assertThat(postCase(firmA, aClient, bType, "Wrong type").status()).isEqualTo(404);
        Map<String, Object> assignB = new HashMap<>(Map.of("clientId", aClient, "caseTypeId", aType, "title", "X",
                "assignedToId", bAdminId));
        assertThat(firmA.post("/api/cases", assignB).status()).isEqualTo(404);

        // Lists never include the other firm
        assertThat(firmA.get("/api/cases?archived=all").json().get("totalItems").asLong()).isZero();
        assertThat(firmA.get("/api/cases?clientId=" + bClient).json().get("totalItems").asLong()).isZero();
        assertThat(firmA.get("/api/case-types").body()).doesNotContain("B type");
        assertThat(firmA.get("/api/cases/assignees").body()).doesNotContain("Case B");

        // Firm B's case is untouched
        TestDevice.Response unchanged = firmB.get("/api/cases/" + bCase);
        assertThat(unchanged.json().get("title").asString()).isEqualTo("B secret matter");
        assertThat(unchanged.json().get("archived").asBoolean()).isFalse();
        assertThat(firmB.get("/api/cases/" + bCase + "/history").json().size()).isEqualTo(1);
    }

    @Test
    void clientPortalLoginOfFirmBCannotSeeFirmACases() {
        TestDevice firmA = registerFirm("Portal A", uniqueEmail("pa"));
        TestDevice firmB = registerFirm("Portal B", uniqueEmail("pb"));
        long aCase = createCase(firmA, createClient(firmA, "A", "Co"), createCaseType(firmA, "T"), "A matter");
        long bClient = createClient(firmB, "B", "Co");
        TestDevice bPortal = invitePortalUser(firmB, bClient, uniqueEmail("bportal"));

        assertThat(bPortal.get("/api/portal/cases/" + aCase).status()).isEqualTo(404);
        assertThat(bPortal.get("/api/portal/cases").json().size()).isZero();
    }

    @Test
    void databaseRejectsCrossTenantCasesAndPortalLinks() {
        TestDevice firmA = registerFirm("DB Case A", uniqueEmail("dca"));
        TestDevice firmB = registerFirm("DB Case B", uniqueEmail("dcb"));
        long aFirmId = firmA.get("/api/auth/me").json().get("firm").get("id").asLong();
        long aUserId = firmA.get("/api/auth/me").json().get("id").asLong();
        long aType = createCaseType(firmA, "T");
        long bClient = createClient(firmB, "B Client", "Co");
        long bCase = createCase(firmB, bClient, createCaseType(firmB, "T"), "B matter");

        // A case that claims Firm A but points at Firm B's client
        assertThatThrownBy(() -> jdbc.update("""
                insert into cases (firm_id, reference, client_id, case_type_id, title, status, created_by, created_at, updated_at)
                values (?, 'X-1', ?, ?, 'x', 'OPEN', ?, now(), now())""", aFirmId, bClient, aType, aUserId))
                .isInstanceOf(DataIntegrityViolationException.class);
        // A history entry that claims Firm A but points at Firm B's case
        assertThatThrownBy(() -> jdbc.update("""
                insert into case_events (firm_id, case_id, actor_user_id, actor_name, event_type, created_at)
                values (?, ?, ?, 'x', 'NOTE', now())""", aFirmId, bCase, aUserId))
                .isInstanceOf(DataIntegrityViolationException.class);
        // A Firm A portal login linked to Firm B's client
        assertThatThrownBy(() -> jdbc.update("""
                insert into users (firm_id, email, password_hash, full_name, role, created_at, updated_at, client_id)
                values (?, 'p@x.test', 'h', 'x', 'CLIENT', now(), now(), ?)""", aFirmId, bClient))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}

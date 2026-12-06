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
}

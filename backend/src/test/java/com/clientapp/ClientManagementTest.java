package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Module 4 + acceptance Tests 2 (creation) and 4 (search). */
class ClientManagementTest extends IntegrationTestBase {

    @Test
    void test2_adminCreatesClientWithAllFields() {
        TestDevice admin = registerFirm("Create Firm", uniqueEmail("create"));
        TestDevice.Response res = admin.post("/api/clients", clientBody("Jane Citizen", "Citizen Holdings"));
        assertThat(res.status()).isEqualTo(201);
        long id = res.json().get("id").asLong();

        JsonNode c = admin.get("/api/clients/" + id).json();
        assertThat(c.get("name").asString()).isEqualTo("Jane Citizen");
        assertThat(c.get("company").asString()).isEqualTo("Citizen Holdings");
        assertThat(c.get("email").asString()).isEqualTo("jane.citizen@client.test");
        assertThat(c.get("phone").asString()).isEqualTo("+61 2 9000 0000");
        assertThat(c.get("address").asString()).isEqualTo("1 George St, Sydney NSW 2000");
        assertThat(c.get("notes").asString()).isEqualTo("General notes about Jane Citizen");
        assertThat(c.get("tags").toString()).isEqualTo("[\"tax\",\"vip\"]");
        assertThat(c.get("status").asString()).isEqualTo("ACTIVE");
        assertThat(c.get("createdBy").asString()).isEqualTo("Create Firm Admin");

        // persisted in MySQL
        assertThat(jdbc.queryForObject("select name from clients where id = ?", String.class, id)).isEqualTo("Jane Citizen");
    }

    @Test
    void updateUsesOptimisticLockingAndDeleteRemovesClient() {
        TestDevice admin = registerFirm("Update Firm", uniqueEmail("update"));
        long id = createClient(admin, "Old Name", "Old Co");

        Map<String, Object> body = new HashMap<>(clientBody("New Name", "New Co"));
        body.put("version", 0);
        TestDevice.Response updated = admin.put("/api/clients/" + id, body);
        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.json().get("version").asLong()).isEqualTo(1);

        // Same stale version again (e.g. a second device that did not reload) -> 409
        TestDevice.Response stale = admin.put("/api/clients/" + id, body);
        assertThat(stale.status()).isEqualTo(409);

        assertThat(admin.delete("/api/clients/" + id).status()).isEqualTo(204);
        assertThat(admin.get("/api/clients/" + id).status()).isEqualTo(404);
    }

    @Test
    void validationErrorsAreReported() {
        TestDevice admin = registerFirm("Valid Firm", uniqueEmail("valid"));
        Map<String, Object> body = new HashMap<>(clientBody("X", "Y"));
        body.put("name", "");
        body.put("email", "bad");
        body.put("status", null);
        body.put("tags", List.of("ok", "<script>"));
        TestDevice.Response res = admin.post("/api/clients", body);
        assertThat(res.status()).isEqualTo(400);
        assertThat(res.json().get("errors").toString()).contains("name", "email", "status", "tags");
    }

    @Test
    void test4_searchByNameAndByCompany() {
        TestDevice admin = registerFirm("Search Firm", uniqueEmail("search"));
        createClient(admin, "Alice Wong", "Harbour Bridge Pty");
        createClient(admin, "Bob Nguyen", "Opera House Ltd");
        createClient(admin, "Carol Wongsakul", "Bondi Traders");

        assertThat(names(admin.get("/api/clients?q=wong"))).containsExactly("Alice Wong", "Carol Wongsakul");
        assertThat(names(admin.get("/api/clients?q=opera"))).containsExactly("Bob Nguyen");
        assertThat(names(admin.get("/api/clients?q=HARBOUR"))).containsExactly("Alice Wong");
        assertThat(names(admin.get("/api/clients?q=nomatch"))).isEmpty();
        // LIKE wildcards are matched literally
        assertThat(names(admin.get("/api/clients?q=%25"))).isEmpty();
    }

    @Test
    void filterByStatusAndTag() {
        TestDevice admin = registerFirm("Filter Firm", uniqueEmail("filter"));
        createClient(admin, "Active One", "A");
        Map<String, Object> lead = new HashMap<>(clientBody("Lead One", "B"));
        lead.put("status", "LEAD");
        lead.put("tags", List.of("prospect"));
        admin.post("/api/clients", lead);

        assertThat(names(admin.get("/api/clients?status=LEAD"))).containsExactly("Lead One");
        assertThat(names(admin.get("/api/clients?tag=prospect"))).containsExactly("Lead One");
        assertThat(names(admin.get("/api/clients?tag=vip"))).containsExactly("Active One");
        assertThat(admin.get("/api/clients/tags").json().toString()).isEqualTo("[\"prospect\",\"tax\",\"vip\"]");
    }

    static List<String> names(TestDevice.Response res) {
        assertThat(res.status()).as(res.body()).isEqualTo(200);
        return res.json().get("items").valueStream().map(n -> n.get("name").asString()).toList();
    }
}

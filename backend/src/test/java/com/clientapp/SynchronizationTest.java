package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Module 6 + acceptance Test 5 (cross-device synchronisation through the backend). */
class SynchronizationTest extends IntegrationTestBase {

    @Test
    void test5_changesOnOneDeviceAreVisibleOnAnother() {
        String adminEmail = uniqueEmail("sync");
        TestDevice deviceA = registerFirm("Sync Firm", adminEmail);
        TestDevice deviceB = login(adminEmail); // same user, second browser
        String memberEmail = uniqueEmail("syncm");
        TestDevice memberDevice = inviteAndAccept(deviceA, memberEmail, "MEMBER");

        long id = createClient(deviceA, "Synced Client", "Sync Co");
        assertThat(deviceB.get("/api/clients/" + id).json().get("name").asString()).isEqualTo("Synced Client");
        assertThat(memberDevice.get("/api/clients/" + id).status()).isEqualTo(200);

        Map<String, Object> body = new HashMap<>(clientBody("Synced Client", "Renamed Co"));
        body.put("version", 0);
        assertThat(memberDevice.put("/api/clients/" + id, body).status()).isEqualTo(200);
        assertThat(deviceA.get("/api/clients/" + id).json().get("company").asString()).isEqualTo("Renamed Co");

        memberDevice.post("/api/clients/" + id + "/notes", Map.of("body", "from device C"));
        assertThat(deviceB.get("/api/clients/" + id + "/notes").json().get(0).get("body").asString())
                .isEqualTo("from device C");

        assertThat(deviceB.delete("/api/clients/" + id).status()).isEqualTo(204);
        assertThat(memberDevice.get("/api/clients/" + id).status()).isEqualTo(404);
    }

    @Test
    void sessionSurvivesAndIsSharedThroughTheDatabase() {
        String email = uniqueEmail("persist");
        TestDevice device = registerFirm("Persist Firm", email);
        // The session lives in MySQL, not in server memory.
        assertThat(jdbc.queryForObject("select count(*) from SPRING_SESSION", Integer.class)).isGreaterThanOrEqualTo(1);
        assertThat(device.get("/api/auth/me").status()).isEqualTo(200);
    }
}

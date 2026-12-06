package com.clientapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.clientapp.support.IntegrationTestBase;
import com.clientapp.support.TestDevice;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Module 1 + acceptance Test 1 (firm registration). */
class AuthenticationTest extends IntegrationTestBase {

    @Test
    void test1_registeringAFirmCreatesAnAdminInThatFirm() {
        String email = uniqueEmail("owner");
        TestDevice device = registerFirm("Acme Accounting", email);

        TestDevice.Response me = device.get("/api/auth/me");
        assertThat(me.status()).isEqualTo(200);
        assertThat(me.json().get("role").asString()).isEqualTo("ADMIN");
        assertThat(me.json().get("email").asString()).isEqualTo(email);
        assertThat(me.json().get("firm").get("name").asString()).isEqualTo("Acme Accounting");

        long firmId = me.json().get("firm").get("id").asLong();
        Map<String, Object> row = jdbc.queryForMap("select firm_id, role, password_hash from users where email = ?", email);
        assertThat(((Number) row.get("firm_id")).longValue()).isEqualTo(firmId);
        assertThat(row.get("role")).isEqualTo("ADMIN");
        assertThat((String) row.get("password_hash")).startsWith("$2a$12$").doesNotContain(PASSWORD);
    }

    @Test
    void passwordHashIsNeverReturnedByTheApi() {
        TestDevice admin = registerFirm("Hash Firm", uniqueEmail("hash"));
        for (String path : new String[] {"/api/auth/me", "/api/users"}) {
            String body = admin.get(path).body();
            assertThat(body).doesNotContain("$2a$").doesNotContainIgnoringCase("password");
        }
    }

    @Test
    void duplicateEmailIsRejected() {
        String email = uniqueEmail("dup");
        registerFirm("First", email);
        TestDevice other = newDevice();
        TestDevice.Response res = other.post("/api/auth/register-firm", Map.of(
                "firmName", "Second", "fullName", "X", "email", email.toUpperCase(), "password", PASSWORD));
        assertThat(res.status()).isEqualTo(409);
    }

    @Test
    void weakPasswordAndInvalidInputAreRejectedWithFieldErrors() {
        TestDevice device = newDevice();
        TestDevice.Response res = device.post("/api/auth/register-firm", Map.of(
                "firmName", "", "fullName", "X", "email", "not-an-email", "password", "short"));
        assertThat(res.status()).isEqualTo(400);
        assertThat(res.json().get("errors").toString()).contains("firmName", "email", "password");
    }

    @Test
    void loginLogoutAndProtectedEndpoints() {
        String email = uniqueEmail("login");
        registerFirm("Login Firm", email);

        TestDevice anonymous = newDevice();
        assertThat(anonymous.get("/api/clients").status()).isEqualTo(401);
        assertThat(anonymous.get("/api/auth/me").status()).isEqualTo(401);

        TestDevice device = login(email);
        assertThat(device.get("/api/clients").status()).isEqualTo(200);

        assertThat(device.post("/api/auth/logout", Map.of()).status()).isEqualTo(204);
        assertThat(device.get("/api/clients").status()).isEqualTo(401);
    }

    @Test
    void wrongPasswordGivesGenericErrorAndAccountLocksAfterRepeatedFailures() {
        String email = uniqueEmail("lock");
        registerFirm("Lock Firm", email);
        TestDevice device = newDevice();

        TestDevice.Response wrong = device.post("/api/auth/login", Map.of("email", email, "password", "WrongPass999"));
        TestDevice.Response unknown = device.post("/api/auth/login", Map.of("email", uniqueEmail("nobody"), "password", "WrongPass999"));
        assertThat(wrong.status()).isEqualTo(401);
        assertThat(unknown.status()).isEqualTo(401);
        assertThat(wrong.json().get("detail").asString()).isEqualTo(unknown.json().get("detail").asString());

        // test profile: 3 failures lock the account
        device.post("/api/auth/login", Map.of("email", email, "password", "WrongPass999"));
        device.post("/api/auth/login", Map.of("email", email, "password", "WrongPass999"));
        TestDevice.Response locked = device.post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        assertThat(locked.status()).isEqualTo(429);
    }

    @Test
    void stateChangingRequestsRequireCsrfToken() {
        TestDevice admin = registerFirm("Csrf Firm", uniqueEmail("csrf"));
        TestDevice.Response res = admin.postWithoutCsrf("/api/clients", clientBody("No Csrf", "Co"));
        assertThat(res.status()).isEqualTo(403);
        assertThat(jdbc.queryForObject("select count(*) from clients", Integer.class)).isZero();
    }

    @Test
    void loginIssuesANewSessionIdAndSessionsAreStoredInMySql() {
        String email = uniqueEmail("fix");
        registerFirm("Fixation Firm", email);
        TestDevice device = newDevice();
        String before = device.sessionCookie();
        device.post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        assertThat(device.sessionCookie()).isNotNull().isNotEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from SPRING_SESSION where PRINCIPAL_NAME = ?",
                Integer.class, email)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void userCanSeeAndRevokeSessionsOnOtherDevices() {
        String email = uniqueEmail("multi");
        TestDevice deviceA = registerFirm("Multi Firm", email);
        TestDevice deviceB = login(email);

        TestDevice.Response sessions = deviceA.get("/api/auth/sessions");
        assertThat(sessions.json().size()).isEqualTo(2);

        assertThat(deviceA.post("/api/auth/sessions/revoke-others", Map.of()).status()).isEqualTo(204);
        assertThat(deviceB.get("/api/clients").status()).isEqualTo(401);
        assertThat(deviceA.get("/api/clients").status()).isEqualTo(200);
    }
}

package com.clientapp.support;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.tidb.TiDBContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the full application against a real database in Docker (Testcontainers).
 * Default: MySQL 8.4. Run with {@code -Dtest.db=mariadb:10.11} (or mariadb:10.4) to test
 * against MariaDB, which is what XAMPP ships, or {@code -Dtest.db=pingcap/tidb:v8.5.4} to test against
 * TiDB, the engine behind the free TiDB Cloud database used by the free deployment (docs/FREE_HOSTING.md).
 * Tests talk to it over real HTTP with cookies and CSRF, like a browser.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final JdbcDatabaseContainer<?> DATABASE = createDatabase(System.getProperty("test.db", "mysql:8.4"));

    static {
        DATABASE.start();
    }

    private static JdbcDatabaseContainer<?> createDatabase(String image) {
        if (image.startsWith("mariadb")) {
            return new MariaDBContainer(image);
        }
        if (image.startsWith("pingcap/tidb")) {
            return new TiDBContainer(image);
        }
        return new MySQLContainer(image);
    }

    public static final String PASSWORD = "Password123";

    @LocalServerPort
    protected int port;

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("SET FOREIGN_KEY_CHECKS = 0");
        for (String table : List.of("case_events", "cases", "case_reference_counters", "case_types",
                "audit_logs", "client_notes", "client_tags", "clients", "invitations", "users",
                "firms", "SPRING_SESSION_ATTRIBUTES", "SPRING_SESSION")) {
            jdbc.execute("TRUNCATE TABLE " + table);
        }
        jdbc.execute("SET FOREIGN_KEY_CHECKS = 1");
    }

    protected TestDevice newDevice() {
        return new TestDevice(port);
    }

    protected static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
    }

    /** Registers a firm on a new device and returns the signed-in device. */
    protected TestDevice registerFirm(String firmName, String email) {
        TestDevice device = newDevice();
        TestDevice.Response res = device.post("/api/auth/register-firm", Map.of(
                "firmName", firmName, "fullName", firmName + " Admin", "email", email, "password", PASSWORD));
        assertThat(res.status()).as(res.body()).isEqualTo(201);
        return device;
    }

    protected TestDevice login(String email) {
        TestDevice device = newDevice();
        TestDevice.Response res = device.post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        assertThat(res.status()).as(res.body()).isEqualTo(200);
        return device;
    }

    protected static Map<String, Object> clientBody(String name, String company) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("company", company);
        body.put("email", name.toLowerCase().replace(' ', '.') + "@client.test");
        body.put("phone", "+61 2 9000 0000");
        body.put("address", "1 George St, Sydney NSW 2000");
        body.put("notes", "General notes about " + name);
        body.put("tags", List.of("vip", "tax"));
        body.put("status", "ACTIVE");
        return body;
    }

    protected long createClient(TestDevice device, String name, String company) {
        TestDevice.Response res = device.post("/api/clients", clientBody(name, company));
        assertThat(res.status()).as(res.body()).isEqualTo(201);
        return res.json().get("id").asLong();
    }

    /** Invites an email as the given role and accepts it on a fresh device. Returns the member's device. */
    protected TestDevice inviteAndAccept(TestDevice admin, String email, String role) {
        TestDevice.Response inv = admin.post("/api/invitations", Map.of("email", email, "role", role));
        assertThat(inv.status()).as(inv.body()).isEqualTo(201);
        String token = tokenFrom(inv.json().get("acceptUrl").asString());
        TestDevice member = newDevice();
        TestDevice.Response accepted = member.post("/api/invitations/accept",
                Map.of("token", token, "fullName", "Member " + email, "password", PASSWORD));
        assertThat(accepted.status()).as(accepted.body()).isEqualTo(201);
        return member;
    }

    protected long createCaseType(TestDevice admin, String name) {
        TestDevice.Response res = admin.post("/api/case-types", Map.of("name", name, "description", name + " work"));
        assertThat(res.status()).as(res.body()).isEqualTo(201);
        return res.json().get("id").asLong();
    }

    protected TestDevice.Response postCase(TestDevice device, long clientId, long typeId, String title) {
        return device.post("/api/cases", Map.of("clientId", clientId, "caseTypeId", typeId, "title", title));
    }

    protected long createCase(TestDevice device, long clientId, long typeId, String title) {
        TestDevice.Response res = postCase(device, clientId, typeId, title);
        assertThat(res.status()).as(res.body()).isEqualTo(201);
        return res.json().get("id").asLong();
    }

    /** Staff invites a client contact to the portal; the contact accepts on a fresh device. */
    protected TestDevice invitePortalUser(TestDevice staff, long clientId, String email) {
        TestDevice.Response inv = staff.post("/api/clients/" + clientId + "/portal-invitations", Map.of("email", email));
        assertThat(inv.status()).as(inv.body()).isEqualTo(201);
        TestDevice portal = newDevice();
        TestDevice.Response accepted = portal.post("/api/invitations/accept", Map.of(
                "token", tokenFrom(inv.json().get("acceptUrl").asString()), "fullName", "Portal " + email,
                "password", PASSWORD));
        assertThat(accepted.status()).as(accepted.body()).isEqualTo(201);
        return portal;
    }

    protected static String tokenFrom(String acceptUrl) {
        return acceptUrl.substring(acceptUrl.indexOf("token=") + "token=".length());
    }
}

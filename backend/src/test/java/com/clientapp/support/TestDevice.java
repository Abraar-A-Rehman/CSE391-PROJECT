package com.clientapp.support;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A simulated browser/device: its own cookie jar (session cookie + XSRF cookie), talking to the
 * real running server over HTTP. Two TestDevice instances = two independent devices.
 */
public class TestDevice {

    public record Response(int status, String body, JsonNode json) { }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final String baseUrl;
    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient http;

    public TestDevice(int port) {
        this.baseUrl = "http://localhost:" + port;
        this.http = HttpClient.newBuilder().cookieHandler(cookies).build();
        get("/api/auth/csrf");
    }

    public Response get(String path) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path)).GET(), false);
    }

    public Response post(String path, Object body) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))), true);
    }

    public Response put(String path, Object body) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .PUT(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))), true);
    }

    public Response patch(String path, Object body) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .method("PATCH", HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))), true);
    }

    public Response delete(String path) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path)).DELETE(), true);
    }

    /** Sends a state-changing request WITHOUT the CSRF header, to prove CSRF protection works. */
    public Response postWithoutCsrf(String path, Object body) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))), false);
    }

    public String sessionCookie() {
        return cookies.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals("CLIENTAPP_SESSION")).map(HttpCookie::getValue).findFirst().orElse(null);
    }

    private Response send(HttpRequest.Builder builder, boolean withCsrf) {
        builder.header("Content-Type", "application/json").header("User-Agent", "TestDevice");
        if (withCsrf) {
            cookies.getCookieStore().getCookies().stream()
                    .filter(c -> c.getName().equals("XSRF-TOKEN")).findFirst()
                    .ifPresent(c -> builder.header("X-XSRF-TOKEN", c.getValue()));
        }
        try {
            HttpResponse<String> res = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String body = res.body();
            JsonNode json = body == null || body.isBlank() ? null : JSON.readTree(body);
            return new Response(res.statusCode(), body, json);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}

package com.clientapp.config;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the {@code app.*} settings in application.yml (all overridable by env vars). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String baseUrl,
        Cors cors,
        Mail mail,
        Security security,
        Invitations invitations) {

    public record Cors(String allowedOrigins) {
        public List<String> allowedOriginList() {
            if (allowedOrigins == null || allowedOrigins.isBlank()) {
                return List.of();
            }
            return Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
    }

    public record Mail(String from, boolean required) { }

    public record Security(int maxFailedLogins, Duration lockoutDuration) { }

    public record Invitations(Duration validity) { }
}

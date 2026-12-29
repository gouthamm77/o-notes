package com.onotes.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

// Hosts like Render, Neon, and Railway give postgres:// URLs, so convert them for JDBC.
public final class DatabaseUrlNormalizer {

    private DatabaseUrlNormalizer() {
    }

    public record JdbcConfig(String url, String username, String password) {
    }

    public static void applyIfPresent() {
        if (hasText(System.getenv("SPRING_DATASOURCE_URL"))
                || hasText(System.getProperty("spring.datasource.url"))) {
            return;
        }

        String rawUrl = System.getenv("DATABASE_URL");
        parse(rawUrl).ifPresent(config -> {
            System.setProperty("spring.datasource.url", config.url());
            if (hasText(config.username())) {
                System.setProperty("spring.datasource.username", config.username());
            }
            if (hasText(config.password())) {
                System.setProperty("spring.datasource.password", config.password());
            }
        });
    }

    public static Optional<JdbcConfig> parse(String rawUrl) {
        if (!hasText(rawUrl)) {
            return Optional.empty();
        }
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("jdbc:")) {
            return Optional.of(new JdbcConfig(trimmed, null, null));
        }
        if (!trimmed.startsWith("postgres://") && !trimmed.startsWith("postgresql://")) {
            return Optional.empty();
        }

        URI uri = URI.create(trimmed);
        String host = uri.getHost();
        if (!hasText(host)) {
            throw new IllegalArgumentException("DATABASE_URL is missing a host.");
        }

        int port = uri.getPort() > 0 ? uri.getPort() : 5432;
        String path = uri.getRawPath();
        String query = uri.getRawQuery();
        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                .append(host)
                .append(':')
                .append(port)
                .append(hasText(path) ? path : "/");
        if (hasText(query)) {
            jdbcUrl.append('?').append(query);
        }

        String username = null;
        String password = null;
        String userInfo = uri.getRawUserInfo();
        if (hasText(userInfo)) {
            int separator = userInfo.indexOf(':');
            if (separator >= 0) {
                username = decode(userInfo.substring(0, separator));
                password = decode(userInfo.substring(separator + 1));
            } else {
                username = decode(userInfo);
            }
        }

        return Optional.of(new JdbcConfig(jdbcUrl.toString(), username, password));
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

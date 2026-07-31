package com.company.employees.admin;

import java.time.Instant;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

@Component
public class KeycloakAccessTokenProvider {
    private static final long REFRESH_SKEW_SECONDS = 30;

    private final RestClient restClient;
    private final KeycloakAdminProperties properties;
    private volatile CachedToken cachedToken;

    public KeycloakAccessTokenProvider(
            RestClient keycloakRestClient,
            KeycloakAdminProperties properties) {
        this.restClient = keycloakRestClient;
        this.properties = properties;
    }

    public String accessToken() {
        CachedToken current = cachedToken;
        Instant now = Instant.now();

        if (current != null && now.isBefore(current.refreshAt())) {
            return current.value();
        }

        synchronized (this) {
            current = cachedToken;
            now = Instant.now();

            if (current != null && now.isBefore(current.refreshAt())) {
                return current.value();
            }

            cachedToken = requestToken(now);
            return cachedToken.value();
        }
    }

    private CachedToken requestToken(Instant now) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());

        JsonNode response = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", properties.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);

        if (response == null || !response.hasNonNull("access_token")) {
            throw new IllegalStateException("Keycloak did not return an access token");
        }

        long expiresIn = response.path("expires_in").asLong(60);
        long usableLifetime = Math.max(1, expiresIn - REFRESH_SKEW_SECONDS);
        return new CachedToken(
                response.get("access_token").asText(),
                now.plusSeconds(usableLifetime));
    }

    private record CachedToken(String value, Instant refreshAt) {}
}

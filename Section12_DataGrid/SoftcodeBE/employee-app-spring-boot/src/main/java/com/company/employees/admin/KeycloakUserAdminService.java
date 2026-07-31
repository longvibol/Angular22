package com.company.employees.admin;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.company.employees.admin.dto.CreateKeycloakUserRequest;
import com.company.employees.admin.dto.CreatedKeycloakUserResponse;
import com.company.employees.support.ConflictException;
import com.fasterxml.jackson.databind.JsonNode;

@Service
public class KeycloakUserAdminService {
    private final RestClient restClient;
    private final KeycloakAdminProperties properties;
    private final KeycloakAccessTokenProvider tokenProvider;

    public KeycloakUserAdminService(
            RestClient keycloakRestClient,
            KeycloakAdminProperties properties,
            KeycloakAccessTokenProvider tokenProvider) {
        this.restClient = keycloakRestClient;
        this.properties = properties;
        this.tokenProvider = tokenProvider;
    }

    public CreatedKeycloakUserResponse createUser(CreateKeycloakUserRequest request) {
        String token = tokenProvider.accessToken();
        String id = create(token, request);

        try {
            password(token, id, request);
            role(token, id, request.role());
        } catch (RuntimeException exception) {
            deleteAfterFailedSetup(token, id, exception);
            throw exception;
        }

        return new CreatedKeycloakUserResponse(id, request.username(), request.email(), request.role());
    }

    private String create(String token, CreateKeycloakUserRequest r) {
        Map<String, Object> user = Map.of(
                "username", r.username().trim(),
                "email", r.email().trim(),
                "firstName", r.firstName().trim(),
                "lastName", r.lastName().trim(),
                "enabled", true,
                "emailVerified", false
        );

        URI location;

        try {
            location = restClient.post()
                    .uri("/admin/realms/{realm}/users", properties.realm())
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(user)
                    .retrieve()
                    .toBodilessEntity()
                    .getHeaders()
                    .getLocation();
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 409) {
                throw new ConflictException(
                        "A Keycloak user with this username or email already exists.");
            }
            throw exception;
        }

        if (location == null) {
            throw new IllegalStateException("Keycloak returned no user location");
        }
        String path = location.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private void password(String token, String userId, CreateKeycloakUserRequest r) {
        restClient.put()
                .uri("/admin/realms/{realm}/users/{id}/reset-password", properties.realm(), userId)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("type", "password", "value", r.password(), "temporary", r.temporaryPassword()))
                .retrieve()
                .toBodilessEntity();
    }

    private void role(String token, String userId, String roleName) {
        JsonNode role = restClient.get()
                .uri("/admin/realms/{realm}/roles/{role}", properties.realm(), roleName)
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .body(JsonNode.class);

        restClient.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.realm(), userId)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(role))
                .retrieve()
                .toBodilessEntity();
    }

    private void deleteAfterFailedSetup(String token, String userId, RuntimeException originalFailure) {
        try {
            restClient.delete()
                    .uri("/admin/realms/{realm}/users/{id}", properties.realm(), userId)
                    .headers(h -> h.setBearerAuth(token))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException cleanupFailure) {
            originalFailure.addSuppressed(cleanupFailure);
        }
    }
}

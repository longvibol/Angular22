package com.company.employees.admin;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.company.employees.admin.dto.CreateKeycloakUserRequest;
import com.company.employees.admin.dto.CreatedKeycloakUserResponse;
import com.fasterxml.jackson.databind.JsonNode;

@Service
public class KeycloakUserAdminService {
    private final RestClient restClient;
    private final KeycloakAdminProperties properties;

    public KeycloakUserAdminService(RestClient keycloakRestClient, KeycloakAdminProperties properties) {
        this.restClient = keycloakRestClient;
        this.properties = properties;
    }

    public CreatedKeycloakUserResponse createUser(CreateKeycloakUserRequest request) {
        String token = token();
        String id = create(token, request);
        password(token, id, request);
        role(token, id, request.role());
        return new CreatedKeycloakUserResponse(id, request.username(), request.email(), request.role());
    }

    private String token() {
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
        return response.get("access_token").asText();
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

        URI location = restClient.post()
                .uri("/admin/realms/{realm}/users", properties.realm())
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(user)
                .retrieve()
                .toBodilessEntity()
                .getHeaders()
                .getLocation();

        if (location == null) throw new IllegalStateException("Keycloak returned no user location");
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
}

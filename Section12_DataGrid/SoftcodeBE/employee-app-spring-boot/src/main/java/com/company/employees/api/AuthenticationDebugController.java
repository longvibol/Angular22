package com.company.employees.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthenticationDebugController {

    @GetMapping("/api/debug/auth")
    public Map<String, Object> authentication(Authentication authentication) {
        Map<String, Object> response = new LinkedHashMap<>();

        if (authentication == null) {
            response.put("authenticated", false);
            response.put("username", null);
            response.put("authorities", java.util.List.of());
            return response;
        }

        response.put("authenticated", authentication.isAuthenticated());
        response.put("authenticationType", authentication.getClass().getName());
        response.put("username", authentication.getName());
        response.put("principal", authentication.getPrincipal());
        response.put("authorities", authentication.getAuthorities());

        return response;
    }
}
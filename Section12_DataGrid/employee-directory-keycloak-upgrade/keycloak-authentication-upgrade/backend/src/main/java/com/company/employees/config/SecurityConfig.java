package com.company.employees.config;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtAudienceValidator;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter)
            throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()

                        .requestMatchers(HttpMethod.GET, "/employees/**")
                        .hasAnyRole("EMPLOYEE_READER", "EMPLOYEE_ADMIN")

                        .requestMatchers(HttpMethod.POST, "/employees/**")
                        .hasRole("EMPLOYEE_ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/employees/**")
                        .hasRole("EMPLOYEE_ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/employees/**")
                        .hasRole("EMPLOYEE_ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/employees/**")
                        .hasRole("EMPLOYEE_ADMIN")

                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                jwtAuthenticationConverter
                        ))
                )
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
            String issuer,

            @Value("${app.security.audience}")
            String audience) {

        NimbusJwtDecoder decoder =
                (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(issuer);

        OAuth2TokenValidator<Jwt> issuerValidator =
                new JwtIssuerValidator(issuer);

        OAuth2TokenValidator<Jwt> audienceValidator =
                new JwtAudienceValidator(List.of(audience));

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator,
                        audienceValidator
                )
        );

        return decoder;
    }

    @Bean
    Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(
                new KeycloakRoleConverter("employee-api")
        );

        return converter;
    }

    static final class KeycloakRoleConverter
            implements Converter<Jwt, Collection<GrantedAuthority>> {

        private final String apiClientId;
        private final JwtGrantedAuthoritiesConverter scopes =
                new JwtGrantedAuthoritiesConverter();

        KeycloakRoleConverter(String apiClientId) {
            this.apiClientId = apiClientId;
        }

        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {
            Set<GrantedAuthority> authorities = new LinkedHashSet<>();

            Collection<GrantedAuthority> scopeAuthorities = scopes.convert(jwt);
            if (scopeAuthorities != null) {
                authorities.addAll(scopeAuthorities);
            }

            extractRealmRoles(jwt).stream()
                    .map(this::toAuthority)
                    .forEach(authorities::add);

            extractClientRoles(jwt, apiClientId).stream()
                    .map(this::toAuthority)
                    .forEach(authorities::add);

            return authorities;
        }

        private GrantedAuthority toAuthority(String role) {
            return new SimpleGrantedAuthority(
                    "ROLE_" + role.trim()
                            .replace('-', '_')
                            .toUpperCase()
            );
        }

        private Set<String> extractRealmRoles(Jwt jwt) {
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            return realmAccess == null ? Set.of() : extractRoles(realmAccess);
        }

        @SuppressWarnings("unchecked")
        private Set<String> extractClientRoles(Jwt jwt, String clientId) {
            Map<String, Object> resourceAccess =
                    jwt.getClaim("resource_access");

            if (resourceAccess == null) {
                return Set.of();
            }

            Object value = resourceAccess.get(clientId);
            if (!(value instanceof Map<?, ?> clientAccess)) {
                return Set.of();
            }

            return extractRoles((Map<String, Object>) clientAccess);
        }

        private Set<String> extractRoles(Map<String, Object> access) {
            Object value = access.get("roles");
            if (!(value instanceof Collection<?> roles)) {
                return Set.of();
            }

            Set<String> result = new LinkedHashSet<>();
            for (Object role : roles) {
                if (role instanceof String name && !name.isBlank()) {
                    result.add(name);
                }
            }
            return result;
        }
    }
}

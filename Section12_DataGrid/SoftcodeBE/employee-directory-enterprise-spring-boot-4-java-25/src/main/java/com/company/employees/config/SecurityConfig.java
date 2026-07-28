package com.company.employees.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration @EnableMethodSecurity
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return PasswordEncoderFactories.createDelegatingPasswordEncoder();}
 @Bean UserDetailsService users(PasswordEncoder encoder,
   @Value("${app.security.admin.username:admin}") String adminUser,@Value("${app.security.admin.password:change-me}") String adminPassword,
   @Value("${app.security.viewer.username:viewer}") String viewerUser,@Value("${app.security.viewer.password:change-me}") String viewerPassword){
   return new InMemoryUserDetailsManager(
     User.withUsername(adminUser).password(encoder.encode(adminPassword)).roles("ADMIN","VIEWER").build(),
     User.withUsername(viewerUser).password(encoder.encode(viewerPassword)).roles("VIEWER").build());
 }
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
   return http.csrf(csrf->csrf.disable()).authorizeHttpRequests(auth->auth.requestMatchers("/actuator/health/**","/actuator/info").permitAll().anyRequest().authenticated())
     .httpBasic(Customizer.withDefaults()).build();
 }
}

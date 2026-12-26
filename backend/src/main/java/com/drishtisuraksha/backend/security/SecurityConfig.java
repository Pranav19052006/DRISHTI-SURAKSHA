package com.drishtisuraksha.backend.security;

import com.drishtisuraksha.backend.exception.AuthenticationExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 6 stateless JWT configuration with Role-Based Access Control (RBAC).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationExceptionHandler authExceptionHandler;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            AuthenticationExceptionHandler authExceptionHandler
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authExceptionHandler = authExceptionHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authExceptionHandler)
                .accessDeniedHandler(authExceptionHandler)
            )
            .authorizeHttpRequests(auth -> auth
                // Public endpoints & WebSocket handshake (STOMP CONNECT validates JWT)
                .requestMatchers(HttpMethod.GET, "/api/v1/health").permitAll()
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()

                // Authenticated user profile, logout & role-scoped notifications
                .requestMatchers("/api/v1/auth/**").authenticated()
                .requestMatchers("/api/v1/notifications/**").authenticated()

                // Analytics, Reports & System Health
                .requestMatchers("/api/v1/system/health").hasRole("ADMIN")
                .requestMatchers("/api/v1/analytics/**").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/v1/reports/**").hasAnyRole("ADMIN", "OPERATOR")

                // Emergency Contacts & Outgoing Calling
                .requestMatchers(HttpMethod.GET, "/api/v1/emergency-contacts/**").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/v1/emergency-contacts/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/calls/test").hasRole("ADMIN")
                .requestMatchers("/api/v1/calls/**").hasAnyRole("ADMIN", "OPERATOR")

                // Map & Location endpoints
                .requestMatchers("/api/v1/map/**").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/v1/locations/**").hasAnyRole("ADMIN", "OPERATOR")

                // User management: ADMIN only
                .requestMatchers("/api/v1/users/**").hasRole("ADMIN")

                // Cameras: ADMIN manages, ADMIN & OPERATOR view
                .requestMatchers(HttpMethod.GET, "/api/v1/cameras/**").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/v1/cameras/**").hasRole("ADMIN")

                // AI detections & integration: ADMIN & OPERATOR
                .requestMatchers("/api/v1/ai/**").hasAnyRole("ADMIN", "OPERATOR")

                // Dashboard analytics: ADMIN & OPERATOR
                .requestMatchers("/api/v1/dashboard/**").hasAnyRole("ADMIN", "OPERATOR")

                // Alerts: ADMIN & OPERATOR
                .requestMatchers("/api/v1/alerts/**").hasAnyRole("ADMIN", "OPERATOR")

                // Response teams: ADMIN manages, ADMIN & OPERATOR view
                .requestMatchers(HttpMethod.GET, "/api/v1/response-teams/**").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/v1/response-teams/**").hasRole("ADMIN")

                // Incident verification & evidence: ADMIN & OPERATOR
                .requestMatchers(HttpMethod.POST, "/api/v1/incidents/*/verify").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers(HttpMethod.POST, "/api/v1/incidents/*/mark-false-alarm").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers(HttpMethod.POST, "/api/v1/incidents/*/false-alarm").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers(HttpMethod.POST, "/api/v1/incidents/*/request-review").hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/v1/incidents/*/evidence/**").hasAnyRole("ADMIN", "OPERATOR")

                // Incidents: ADMIN & OPERATOR
                .requestMatchers("/api/v1/incidents/**").hasAnyRole("ADMIN", "OPERATOR")

                // Simulated dispatch: RESPONDER has /my and status updates; ADMIN & OPERATOR manage dispatches
                .requestMatchers(HttpMethod.GET, "/api/v1/dispatch/my").hasRole("RESPONDER")
                .requestMatchers(HttpMethod.GET, "/api/v1/dispatch/{id}").hasAnyRole("ADMIN", "OPERATOR", "RESPONDER")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/dispatch/{id}/status").hasAnyRole("ADMIN", "OPERATOR", "RESPONDER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/dispatch/{id}/status").hasAnyRole("ADMIN", "OPERATOR", "RESPONDER")
                .requestMatchers("/api/v1/dispatch/**").hasAnyRole("ADMIN", "OPERATOR")

                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}

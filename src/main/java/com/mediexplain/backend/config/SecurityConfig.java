package com.mediexplain.backend.config;

import com.mediexplain.backend.mapper.ErrorMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {
    private final ObjectMapper json;
    private final ErrorMapper errors;
    private final Environment environment;

    @Value("${mediexplain.frontend:http://localhost:5173}")
    private String frontend;

    @Bean
    UserDetailsService users(@Value("${mediexplain.local-password:}") String password) {
        var users = new InMemoryUserDetailsManager();
        if (!password.isBlank() && environment.acceptsProfiles(Profiles.of("local"))) {
            if (password.length() < 16) throw new IllegalStateException("Local password must be at least 16 characters");
            users.createUser(User.withUsername("developer")
                    .password("{bcrypt}" + new BCryptPasswordEncoder().encode(password)).roles("LOCAL").build());
        }
        return users;
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http, ObjectProvider<ClientRegistrationRepository> clients,
                            @Value("${mediexplain.local-password:}") String password) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(frontend));
        cors.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN", "Idempotency-Key"));
        cors.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        http.cors(c -> c.configurationSource(source))
            .authorizeHttpRequests(a -> a.requestMatchers("/actuator/health", "/csrf").permitAll()
                    .anyRequest().authenticated())
            .requestCache(c -> c.disable())
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex) -> error(req,res,401))
                    .accessDeniedHandler((req,res,ex) -> error(req,res,403)))
            .logout(l -> l.logoutSuccessHandler((req,res,auth) -> res.setStatus(204)));
        if (clients.getIfAvailable() != null) {
            http.oauth2Login(o -> o.defaultSuccessUrl(frontend + "/app", true)
                    .failureHandler((req,res,ex) -> error(req,res,401)));
        }
        if (!password.isBlank() && environment.acceptsProfiles(Profiles.of("local"))) {
            http.formLogin(f -> f.loginProcessingUrl("/local/login")
                    .successHandler((req,res,auth) -> res.setStatus(204))
                    .failureHandler((req,res,ex) -> error(req,res,401)).permitAll());
        }
        return http.build();
    }

    private void error(HttpServletRequest req, HttpServletResponse res, int status) throws IOException {
        var id = UUID.randomUUID();
        res.setStatus(status);
        res.setContentType("application/json");
        res.setHeader("X-Request-ID", id.toString());
        res.setHeader("Cache-Control", "no-store");
        json.writeValue(res.getOutputStream(), errors.toResponse(status,
                status == 401 ? "AUTHENTICATION_REQUIRED" : "ACCESS_DENIED",
                status == 401 ? "Sign in to continue." : "Access denied.", req.getRequestURI(), id, List.of()));
    }
}

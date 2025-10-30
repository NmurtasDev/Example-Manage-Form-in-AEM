package net.nicolamurtas.formservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security configuration for Mutual TLS authentication.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Configure security filter chain with X.509 client certificate authentication.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Require X.509 client certificate authentication
            .x509(x509 -> x509
                .subjectPrincipalRegex("CN=(.*?)(?:,|$)")
                .userDetailsService(userDetailsService())
            )
            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/**").permitAll()  // Health checks
                .requestMatchers("/api/**").authenticated()    // All API endpoints require authentication
                .anyRequest().authenticated()
            )
            // Disable CSRF for API (be careful in production)
            .csrf(csrf -> csrf.disable());

        return http.build();
    }

    /**
     * UserDetailsService for X.509 certificates.
     * In a real application, you would verify the client certificate CN against a database.
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            // In a real application, verify the client certificate CN
            // For now, accept any valid client certificate
            if (username != null && !username.trim().isEmpty()) {
                return User.builder()
                    .username(username)
                    .password("")  // Password not needed for cert auth
                    .authorities(AuthorityUtils.createAuthorityList("ROLE_USER", "ROLE_CLIENT"))
                    .build();
            }
            throw new UsernameNotFoundException("Invalid client certificate");
        };
    }
}

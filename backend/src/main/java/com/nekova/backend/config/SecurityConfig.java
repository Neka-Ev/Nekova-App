package com.nekova.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll() // Allow auth endpoints
                        .requestMatchers("/api/ai/**").permitAll() // Allow AI endpoints (User validation handled in
                                                                   // service)
                        .requestMatchers("/api/posts/**").permitAll() // Allow posts endpoints
                        .requestMatchers("/api/comments/**").permitAll() // Allow comments endpoints
                        .requestMatchers("/api/users/**").permitAll() // Allow user profile endpoints
                        .requestMatchers("/api/messages/**").permitAll() // Allow messages endpoints
                        .requestMatchers("/uploads/**").permitAll() // Allow uploaded media to be publicly accessible
                        .requestMatchers("/default-images/**").permitAll() // Allow built-in default images
                        .requestMatchers("/api/analytics/**", "/api/study-center/**").permitAll() // Allow telemetry and
                                                                                                  // study-center
                                                                                                  // endpoints
                        .requestMatchers("/api/developer/**", "/api/projects/**", "/api/knowledge/**").permitAll() // Phase-1:
                                                                                                                   // role
                                                                                                                   // check
                                                                                                                   // in
                                                                                                                   // developer
                                                                                                                   // services
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll() // Allow OPTIONS requests for CORS
                                                                                // preflight
                        .anyRequest().authenticated() // Secure everything else
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}

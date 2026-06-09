package com.stockmanagement.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public org.springframework.security.authentication.dao.DaoAuthenticationProvider authenticationProvider() {
        org.springframework.security.authentication.dao.DaoAuthenticationProvider authProvider = new org.springframework.security.authentication.dao.DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exception -> exception.authenticationEntryPoint(
                    (request, response, authException) -> response.sendError(401, "Unauthorized")
            ))
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth
                    // Public endpoints
                    .requestMatchers("/api/auth/**").permitAll()
                    .requestMatchers("/api/uploads/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/settings/logo").permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                    
                    // Settings configuration endpoint requires ADMIN
                    .requestMatchers("/api/settings/**").hasRole("ADMIN")
                    
                    // User / Role Management endpoints require ADMIN
                    .requestMatchers("/api/users/**").hasRole("ADMIN")
                    .requestMatchers("/api/roles/**").hasRole("ADMIN")
                    
                    // Excel Export endpoints require ADMIN
                    .requestMatchers("/api/in-stock/export/excel", "/api/incoming-stock/export/excel", "/in-stock/export/excel", "/incoming-stock/export/excel").hasRole("ADMIN")
                    .requestMatchers("/api/out-stock/export/excel", "/api/dispatch/export/excel", "/dispatch/export/excel").hasRole("ADMIN")
                    
                    // Specific Write methods on In/Out stock require ADMIN or VIEWER
                    .requestMatchers(HttpMethod.POST, "/api/in-stock/**", "/api/incoming-stock/**", "/in-stock/**", "/incoming-stock/**").hasAnyRole("ADMIN", "VIEWER")
                    .requestMatchers(HttpMethod.PUT, "/api/in-stock/**", "/api/incoming-stock/**", "/in-stock/**", "/incoming-stock/**").hasAnyRole("ADMIN", "VIEWER")
                    .requestMatchers(HttpMethod.DELETE, "/api/in-stock/**", "/api/incoming-stock/**", "/in-stock/**", "/incoming-stock/**").hasAnyRole("ADMIN", "VIEWER")
                    
                    .requestMatchers(HttpMethod.POST, "/api/out-stock/**", "/api/dispatch/**", "/dispatch/**").hasAnyRole("ADMIN", "VIEWER")
                    .requestMatchers(HttpMethod.PUT, "/api/out-stock/**", "/api/dispatch/**", "/dispatch/**").hasAnyRole("ADMIN", "VIEWER")
                    .requestMatchers(HttpMethod.DELETE, "/api/out-stock/**", "/api/dispatch/**", "/dispatch/**").hasAnyRole("ADMIN", "VIEWER")
                    
                    // Dashboard and Reads are open to both ADMIN and VIEWERS
                    .requestMatchers("/api/dashboard/**").hasAnyRole("ADMIN", "VIEWER")
                    .requestMatchers(HttpMethod.GET, "/api/in-stock/**", "/api/incoming-stock/**", "/in-stock/**", "/incoming-stock/**").hasAnyRole("ADMIN", "VIEWER")
                    .requestMatchers(HttpMethod.GET, "/api/out-stock/**", "/api/dispatch/**", "/dispatch/**").hasAnyRole("ADMIN", "VIEWER")
                    
                    .anyRequest().authenticated()
            );

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

}

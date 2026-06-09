package ua.tqs.tocanet.sportequipmentrenting.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            // API REST, sem CSRF nem sessão
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sess ->
                sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> auth
                // --- AUTH (público) ---
                .requestMatchers("/auth/register", "/auth/login").permitAll()

                // --- ficheiros estáticos / frontend (público) ---
                .requestMatchers(
                        "/", "/index.html",
                        "/login.html", "/register.html",
                        "/item.html", "/my_bookings.html", "/owner.html",
                        "/owner_items.html", "/owner_bookings.html",
                        "/admin.html",
                        "/css/**", "/js/**", "/images/**",
                        "/equipment_images/**", "/favicon.ico",
                        "/swagger-ui/**", "/v3/api-docs/**"
                ).permitAll()

                // --- enums & pesquisa de equipamentos (público) ---
                .requestMatchers(HttpMethod.GET, "/items/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/enums/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/geo/**").permitAll()

                // --- bookings & payments: requerem login ---
                .requestMatchers("/bookings/**").authenticated()
                .requestMatchers("/payments/**").authenticated()
                .requestMatchers("/users/**").authenticated()

                // --- endpoints 'owner' (apenas OWNER ou ADMIN) ---
                .requestMatchers(HttpMethod.POST, "/items/**").hasAnyAuthority("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/items/**").hasAnyAuthority("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/items/**").hasAnyAuthority("OWNER", "ADMIN")

                //prefixos específicos
                .requestMatchers("/owner/**").hasAnyAuthority("OWNER", "ADMIN")
                // --- endpoints 'admin' (apenas ADMIN) ---
                .requestMatchers("/admin/**").hasAuthority("ADMIN")

                // qualquer outra rota: precisa de estar autenticado
                .anyRequest().authenticated()
            )

  
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // BCrypt para codificar passwords (usado no AuthService)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
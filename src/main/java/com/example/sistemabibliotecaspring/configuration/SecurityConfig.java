package com.example.sistemabibliotecaspring.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final JwtAuthenticatorFilter jwtAuthenticatorFilter;

    private static final String[] ROTAS_PUBLICAS = {
            "/usuarios/criar_conta",
            "/usuarios/login"
    };

    public SecurityConfig(JwtAuthenticatorFilter jwtAuthenticatorFilter) {
        this.jwtAuthenticatorFilter = jwtAuthenticatorFilter;
    }

    public static List<String> getRotasPublicas() {
        return List.of(ROTAS_PUBLICAS);
    }

    public static List<String> getRotasSemFiltro() {
        String[] rotasSemFiltro = {
                "/usuarios/login"
        };

        return List.of(rotasSemFiltro);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorizeRequests -> {
                    authorizeRequests.requestMatchers(
                            "/usuarios/listar"
                            ).hasRole("ADMIN");

                    authorizeRequests.requestMatchers(ROTAS_PUBLICAS)
                            .permitAll()
                                .anyRequest().authenticated();
                })
                .httpBasic(httpBasic ->{})
                .addFilterBefore(jwtAuthenticatorFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}

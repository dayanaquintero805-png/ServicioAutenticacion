
package com.example.servicioautenticacion.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class ConfiguracionSeguridad {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            .csrf(csrf -> csrf.disable())

            .formLogin(form -> form.disable())

            .httpBasic(basic -> basic.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))

            .authorizeHttpRequests(auth -> auth

                // Permitir solicitudes de verificación CORS.
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Rutas públicas.
                .requestMatchers(
                    "/api/auth/registro",
                    "/api/auth/login",
                    "/api/auth/recuperar",
                    "/api/auth/restablecer"
                ).permitAll()

                // Solo ADMIN puede acceder a rutas administrativas.
                .requestMatchers("/api/admin/**")
                .access((authentication, context) ->
                    new AuthorizationDecision(
                        esAdministrador(context.getRequest())
                    )
                )

                // Se necesita una sesión activa para consultar
                // registros emocionales y reflexiones.
                .requestMatchers(
                    "/api/registros/**",
                    "/api/reflexiones/**",
                    "/api/auth/sesion",
                    "/api/auth/mantener-sesion",
                    "/api/auth/logout"
                )
                .access((authentication, context) ->
                    new AuthorizationDecision(
                        tieneSesionActiva(context.getRequest())
                    )
                )

                // Bloquear cualquier otra ruta API no autorizada.
                .requestMatchers("/api/**").denyAll()

                // Permitir el resto de recursos.
                .anyRequest().permitAll()
            );

        return http.build();
    }

    // ==========================================
    // VERIFICAR SESIÓN ACTIVA
    // ==========================================

    private boolean tieneSesionActiva(HttpServletRequest request) {

        HttpSession sesion = request.getSession(false);

        return sesion != null
                && sesion.getAttribute("usuarioAutenticado") instanceof String;
    }

    // ==========================================
    // VERIFICAR ROL ADMIN
    // ==========================================

    private boolean esAdministrador(HttpServletRequest request) {

        HttpSession sesion = request.getSession(false);

        if (sesion == null) {
            return false;
        }

        String usuario =
                (String) sesion.getAttribute("usuarioAutenticado");

        String rol =
                (String) sesion.getAttribute("rolAutenticado");

        return usuario != null
                && "ADMIN".equals(rol);
    }

    // ==========================================
    // CONFIGURACIÓN CORS
    // ==========================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuracion = new CorsConfiguration();

        configuracion.setAllowedOrigins(List.of(
            "https://dayanaquintero805-png.github.io"
        ));

        configuracion.setAllowedMethods(List.of(
            "GET",
            "POST",
            "PUT",
            "DELETE",
            "OPTIONS"
        ));

        configuracion.setAllowedHeaders(List.of("*"));

        configuracion.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource origen =
                new UrlBasedCorsConfigurationSource();

        origen.registerCorsConfiguration("/**", configuracion);

        return origen;
    }
}

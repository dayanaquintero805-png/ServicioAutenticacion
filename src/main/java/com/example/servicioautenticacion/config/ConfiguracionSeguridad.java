
package com.example.servicioautenticacion.config;

import com.example.servicioautenticacion.Usuario;
import com.example.servicioautenticacion.UsuarioRepository;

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
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UsuarioRepository usuarioRepository) throws Exception {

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

                // Solo cuentas ADMIN activas.
                .requestMatchers("/api/admin/**")
                .access((authentication, context) ->
                    new AuthorizationDecision(
                        esAdministradorActivo(
                            context.getRequest(),
                            usuarioRepository
                        )
                    )
                )

                // Rutas que necesitan una cuenta activa.
                .requestMatchers(
                    "/api/registros/**",
                    "/api/reflexiones/**",
                    "/api/auth/sesion",
                    "/api/auth/mantener-sesion"
                )
                .access((authentication, context) ->
                    new AuthorizationDecision(
                        tieneCuentaActiva(
                            context.getRequest(),
                            usuarioRepository
                        )
                    )
                )

                // Permitir cerrar sesión incluso si la cuenta
                // fue desactivada.
                .requestMatchers("/api/auth/logout").permitAll()

                // Bloquear cualquier otra ruta API.
                .requestMatchers("/api/**").denyAll()

                // Permitir el resto de recursos.
                .anyRequest().permitAll()
            );

        return http.build();
    }

    // ==========================================
    // VERIFICAR CUENTA ACTIVA
    // ==========================================

    private boolean tieneCuentaActiva(
            HttpServletRequest request,
            UsuarioRepository usuarioRepository) {

        HttpSession sesion = request.getSession(false);

        if (sesion == null) {
            return false;
        }

        String nombreUsuario =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (nombreUsuario == null) {
            return false;
        }

        Usuario usuario = usuarioRepository
                .findByUsuario(nombreUsuario)
                .orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            return false;
        }

        return true;
    }

    // ==========================================
    // VERIFICAR ADMINISTRADOR ACTIVO
    // ==========================================

    private boolean esAdministradorActivo(
            HttpServletRequest request,
            UsuarioRepository usuarioRepository) {

        HttpSession sesion = request.getSession(false);

        if (sesion == null) {
            return false;
        }

        String nombreUsuario =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (nombreUsuario == null) {
            return false;
        }

        Usuario usuario = usuarioRepository
                .findByUsuario(nombreUsuario)
                .orElse(null);

        return usuario != null
                && usuario.isActivo()
                && "ADMIN".equalsIgnoreCase(usuario.getRol());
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

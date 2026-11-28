
package com.example.servicioautenticacion.controller;

import com.example.servicioautenticacion.ServicioContrasenas;
import com.example.servicioautenticacion.ServicioCorreo;
import com.example.servicioautenticacion.ServicioRecuperacion;
import com.example.servicioautenticacion.Usuario;
import com.example.servicioautenticacion.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final ServicioContrasenas servicioContrasenas;
    private final ServicioCorreo servicioCorreo;
    private final ServicioRecuperacion servicioRecuperacion;

    public AuthController(
            UsuarioRepository usuarioRepository,
            ServicioContrasenas servicioContrasenas,
            ServicioCorreo servicioCorreo,
            ServicioRecuperacion servicioRecuperacion) {

        this.usuarioRepository = usuarioRepository;
        this.servicioContrasenas = servicioContrasenas;
        this.servicioCorreo = servicioCorreo;
        this.servicioRecuperacion = servicioRecuperacion;
    }

    // ==========================================
    // REGISTRO DE USUARIOS
    // ==========================================

    @PostMapping("/registro")
    public ResponseEntity<Map<String, String>> registrar(
            @RequestBody Usuario usuario) {

        if (usuario.getUsuario() == null
                || usuario.getUsuario().isBlank()
                || usuario.getContrasena() == null
                || usuario.getContrasena().isBlank()) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "El usuario y la contraseña son obligatorios."));
        }

        if (usuario.getUsuario().length() > 100
                || usuario.getContrasena().length() < 8
                || usuario.getContrasena().length() > 72) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "El usuario debe tener máximo 100 caracteres y "
                            + "la contraseña entre 8 y 72 caracteres."));
        }

        String nombreUsuario = usuario.getUsuario().trim();

        if (usuarioRepository.existsByUsuario(nombreUsuario)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("mensaje", "El usuario ya está registrado."));
        }

        String correo = usuario.getCorreo();

        if (correo == null || correo.isBlank()
                || correo.length() > 150
                || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "Ingresa un correo electrónico válido."));
        }

        correo = correo.trim().toLowerCase();

        if (usuarioRepository.existsByCorreo(correo)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("mensaje", "El correo ya está registrado."));
        }

        // Las cuentas públicas siempre serán USUARIO y estarán activas.
        Usuario nuevoUsuario = new Usuario(
                nombreUsuario,
                servicioContrasenas.codificar(usuario.getContrasena()),
                correo
        );

        nuevoUsuario.setRol("USUARIO");
        nuevoUsuario.setActivo(true);

        usuarioRepository.save(nuevoUsuario);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of("mensaje", "Usuario registrado correctamente."));
    }

    // ==========================================
    // INICIO DE SESIÓN
    // ==========================================

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> iniciarSesion(
            @RequestBody Usuario usuario,
            HttpServletRequest request) {

        if (usuario.getUsuario() == null
                || usuario.getUsuario().isBlank()
                || usuario.getContrasena() == null
                || usuario.getContrasena().isBlank()) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "El usuario y la contraseña son obligatorios."));
        }

        Usuario guardado = usuarioRepository
                .findByUsuario(usuario.getUsuario().trim())
                .orElse(null);

        if (guardado == null
                || !servicioContrasenas.verificar(
                        usuario.getContrasena(),
                        guardado.getContrasena())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje", "Error en la autenticación."));
        }

        // Bloquear cuentas desactivadas.
        if (!guardado.isActivo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    Map.of("mensaje",
                            "Esta cuenta se encuentra desactivada. "
                            + "Contacta al administrador."));
        }

        // Las cuentas antiguas sin rol quedan como USUARIO.
        if (guardado.getRol() == null
                || guardado.getRol().isBlank()) {

            guardado.setRol("USUARIO");
            usuarioRepository.save(guardado);
        }

        // Renovar la sesión después de autenticar.
        HttpSession sesionAnterior = request.getSession(false);

        if (sesionAnterior != null) {
            sesionAnterior.invalidate();
        }

        HttpSession nuevaSesion = request.getSession(true);

        nuevaSesion.setAttribute(
                "usuarioAutenticado",
                guardado.getUsuario());

        nuevaSesion.setAttribute(
                "rolAutenticado",
                guardado.getRol());

        return ResponseEntity.ok(
                Map.of(
                        "mensaje", "Autenticación satisfactoria.",
                        "usuario", guardado.getUsuario(),
                        "rol", guardado.getRol()
                ));
    }

    // ==========================================
    // RECUPERACIÓN DE CONTRASEÑA
    // ==========================================

    @PostMapping("/recuperar")
    public ResponseEntity<Map<String, String>> recuperarContrasena(
            @RequestBody Map<String, String> datos) {

        String correo = datos.get("correo");

        if (correo == null || correo.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "El correo es obligatorio."));
        }

        String correoNormalizado = correo.trim().toLowerCase();

        var usuarioEncontrado =
                usuarioRepository.findByCorreo(correoNormalizado);

        usuarioEncontrado.ifPresent(usuario -> {

            String token = servicioRecuperacion.generarToken();

            servicioRecuperacion.guardarToken(token, usuario);

            String enlace =
                    "https://dayanaquintero805-png.github.io/TakeCareWebNueva/"
                    + "?token=" + token;

            servicioCorreo.enviarCorreoRecuperacion(
                    usuario.getCorreo(), enlace);
        });

        return ResponseEntity.ok(
                Map.of("mensaje",
                        "Si el correo está registrado, recibirás instrucciones para recuperar tu contraseña."));
    }

    // ==========================================
    // RESTABLECER CONTRASEÑA
    // ==========================================

    @PostMapping("/restablecer")
    public ResponseEntity<Map<String, String>> restablecerContrasena(
            @RequestBody Map<String, String> datos) {

        String token = datos.get("token");
        String nuevaContrasena = datos.get("contrasena");

        if (token == null || token.isBlank()
                || nuevaContrasena == null
                || nuevaContrasena.length() < 8
                || nuevaContrasena.length() > 72) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "El enlace o la nueva contraseña no son válidos."));
        }

        boolean actualizado =
                servicioRecuperacion.restablecerContrasena(
                        token,
                        nuevaContrasena,
                        servicioContrasenas);

        if (!actualizado) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "El enlace ha expirado o ya fue utilizado."));
        }

        return ResponseEntity.ok(
                Map.of("mensaje",
                        "La contraseña se actualizó correctamente."));
    }

    // ==========================================
    // COMPROBAR SESIÓN ACTIVA
    // ==========================================

    @GetMapping("/sesion")
    public ResponseEntity<Map<String, String>> comprobarSesion(
            HttpSession sesion) {

        String nombreUsuario =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (nombreUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje", "La sesión ha expirado."));
        }

        Usuario usuario = usuarioRepository
                .findByUsuario(nombreUsuario)
                .orElse(null);

        // Comprobar que la cuenta siga activa.
        if (usuario == null || !usuario.isActivo()) {
            sesion.invalidate();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje",
                            "La cuenta no está disponible. Inicia sesión nuevamente."));
        }

        String rol = usuario.getRol();

        if (rol == null || rol.isBlank()) {
            rol = "USUARIO";
        }

        // Actualizar el rol de la sesión con el valor de la base de datos.
        sesion.setAttribute("rolAutenticado", rol);

        return ResponseEntity.ok(
                Map.of(
                        "usuario", usuario.getUsuario(),
                        "rol", rol
                ));
    }

    // ==========================================
    // MANTENER SESIÓN ACTIVA
    // ==========================================

    @PostMapping("/mantener-sesion")
    public ResponseEntity<Map<String, String>> mantenerSesion(
            HttpSession sesion) {

        String nombreUsuario =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (nombreUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje", "La sesión ha expirado."));
        }

        Usuario usuario = usuarioRepository
                .findByUsuario(nombreUsuario)
                .orElse(null);

        // Cerrar la sesión si la cuenta fue desactivada.
        if (usuario == null || !usuario.isActivo()) {
            sesion.invalidate();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje",
                            "La cuenta no está disponible."));
        }

        String rol = usuario.getRol();

        if (rol == null || rol.isBlank()) {
            rol = "USUARIO";
        }

        sesion.setAttribute("rolAutenticado", rol);

        return ResponseEntity.ok(
                Map.of("mensaje", "La sesión continúa activa."));
    }

    // ==========================================
    // CERRAR SESIÓN
    // ==========================================

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> cerrarSesion(
            HttpSession sesion) {

        sesion.invalidate();

        return ResponseEntity.ok(
                Map.of("mensaje", "Sesión cerrada correctamente."));
    }
}

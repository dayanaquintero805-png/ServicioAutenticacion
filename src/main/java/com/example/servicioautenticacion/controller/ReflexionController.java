
package com.example.servicioautenticacion;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reflexiones")
public class ReflexionController {

    private final ReflexionRepository reflexionRepository;
    private final UsuarioRepository usuarioRepository;

    public ReflexionController(
            ReflexionRepository reflexionRepository,
            UsuarioRepository usuarioRepository) {
        this.reflexionRepository = reflexionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping
    public ResponseEntity<?> guardarReflexion(
            @RequestBody Reflexion reflexion,
            HttpSession sesion) {

        String usuarioAutenticado =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (usuarioAutenticado == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje",
                            "Debes iniciar sesión para guardar una reflexión.")
            );
        }

        Usuario usuario = usuarioRepository
                .findByUsuario(usuarioAutenticado)
                .orElse(null);

        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje", "No se encontró la cuenta autenticada.")
            );
        }

        if (reflexion.getContenido() == null
                || reflexion.getContenido().isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "Debes escribir una reflexión.")
            );
        }

        if (reflexion.getContenido().trim().length() > 250) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "La reflexión no puede superar los 250 caracteres.")
            );
        }

        reflexion.setUsuario(usuario);
        reflexion.setNombreUsuario(usuario.getUsuario());
        reflexion.setContenido(reflexion.getContenido().trim());
        reflexion.setFecha(LocalDateTime.now());

        Reflexion guardada = reflexionRepository.save(reflexion);

        return ResponseEntity.status(HttpStatus.CREATED).body(guardada);
    }

    @GetMapping("/{nombreUsuario}")
    public ResponseEntity<List<Reflexion>> listarReflexiones(
            @PathVariable String nombreUsuario,
            HttpSession sesion) {

        String usuarioAutenticado =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (usuarioAutenticado == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!usuarioAutenticado.equals(nombreUsuario)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        if (nombreUsuario.isBlank() || nombreUsuario.length() > 100) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(
                reflexionRepository.findByUsuario_UsuarioOrderByFechaDesc(nombreUsuario)
        );
    }
}

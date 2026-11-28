
package com.example.servicioautenticacion.controller;

import com.example.servicioautenticacion.RegistroEmocional;
import com.example.servicioautenticacion.RegistroEmocionalRepository;
import com.example.servicioautenticacion.Usuario;
import com.example.servicioautenticacion.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/registros")
public class RegistroEmocionalController {

    private final RegistroEmocionalRepository registroRepository;
    private final UsuarioRepository usuarioRepository;

    public RegistroEmocionalController(
            RegistroEmocionalRepository registroRepository,
            UsuarioRepository usuarioRepository) {
        this.registroRepository = registroRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> guardarRegistro(
            @RequestBody RegistroEmocional registro,
            HttpSession sesion) {

        String usuarioAutenticado =
                (String) sesion.getAttribute("usuarioAutenticado");

        if (usuarioAutenticado == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("mensaje", "Debes iniciar sesión para guardar un registro.")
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

        if (registro.getFecha() == null
                || registro.getEstadoAnimo() == null
                || registro.getEstadoAnimo().isBlank()) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "La fecha y el estado de ánimo son obligatorios.")
            );
        }

        if (registro.getEstadoAnimo().trim().length() > 50
                || (registro.getComentario() != null
                && registro.getComentario().length() > 250)) {

            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "Revisa la longitud de los datos ingresados.")
            );
        }

        String estado = registro.getEstadoAnimo().trim();

        if (!List.of("Feliz", "Tranquila", "Normal", "Triste")
                .contains(estado)) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "El estado de ánimo no es válido.")
            );
        }

        registro.setUsuario(usuario);
        registro.setNombreUsuario(usuario.getUsuario());
        registro.setEstadoAnimo(estado);

        if (registro.getComentario() != null) {
            registro.setComentario(registro.getComentario().trim());
        }

        registroRepository.save(registro);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of("mensaje", "Registro emocional guardado correctamente.")
        );
    }

    @GetMapping("/{nombreUsuario}")
    public ResponseEntity<List<RegistroEmocional>> consultarRegistros(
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
                registroRepository.findByUsuario_UsuarioOrderByIdDesc(nombreUsuario)
        );
    }
}


package com.example.servicioautenticacion.controller;

import com.example.servicioautenticacion.Usuario;
import com.example.servicioautenticacion.UsuarioAdminDTO;
import com.example.servicioautenticacion.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UsuarioRepository usuarioRepository;

    public AdminController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    // ==========================================
    // VERIFICAR PERMISOS DE ADMINISTRADOR
    // ==========================================

    private boolean esAdministrador(HttpSession sesion) {

        String rol = (String) sesion.getAttribute("rolAutenticado");

        return "ADMIN".equalsIgnoreCase(rol);
    }

    private ResponseEntity<Map<String, String>> accesoDenegado() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                Map.of("mensaje",
                        "No tienes permisos para realizar esta acción."));
    }

    // ==========================================
    // CONVERTIR USUARIO A DTO
    // ==========================================

    private UsuarioAdminDTO convertirDTO(Usuario usuario) {

        return new UsuarioAdminDTO(
                usuario.getId(),
                usuario.getUsuario(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.isActivo()
        );
    }

    // ==========================================
    // LISTAR TODOS LOS USUARIOS
    // ==========================================

    @GetMapping("/usuarios")
    public ResponseEntity<?> listarUsuarios(HttpSession sesion) {

        if (!esAdministrador(sesion)) {
            return accesoDenegado();
        }

        List<UsuarioAdminDTO> usuarios =
                usuarioRepository.findAll()
                        .stream()
                        .map(this::convertirDTO)
                        .toList();

        return ResponseEntity.ok(usuarios);
    }

    // ==========================================
    // BUSCAR USUARIOS
    // ==========================================

    @GetMapping("/usuarios/buscar")
    public ResponseEntity<?> buscarUsuarios(
            @RequestParam String termino,
            HttpSession sesion) {

        if (!esAdministrador(sesion)) {
            return accesoDenegado();
        }

        if (termino == null || termino.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "Debes escribir un nombre o correo para buscar."));
        }

        List<UsuarioAdminDTO> usuarios =
                usuarioRepository.buscarUsuarios(termino.trim())
                        .stream()
                        .map(this::convertirDTO)
                        .toList();

        return ResponseEntity.ok(usuarios);
    }

    // ==========================================
    // DESACTIVAR USUARIO
    // ==========================================

    @PutMapping("/usuarios/{id}/desactivar")
    public ResponseEntity<?> desactivarUsuario(
            @PathVariable Long id,
            HttpSession sesion) {

        if (!esAdministrador(sesion)) {
            return accesoDenegado();
        }

        String administrador =
                (String) sesion.getAttribute("usuarioAutenticado");

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of("mensaje", "El usuario no existe."));
        }

        if (usuario.getUsuario().equals(administrador)) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "No puedes desactivar tu propia cuenta."));
        }

        if ("ADMIN".equalsIgnoreCase(usuario.getRol())) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "No se pueden desactivar cuentas administradoras desde este panel."));
        }

        if (!usuario.isActivo()) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "La cuenta ya está desactivada."));
        }

        usuario.setActivo(false);
        usuarioRepository.save(usuario);

        return ResponseEntity.ok(
                Map.of("mensaje",
                        "La cuenta se desactivó correctamente."));
    }

    // ==========================================
    // REACTIVAR USUARIO
    // ==========================================

    @PutMapping("/usuarios/{id}/activar")
    public ResponseEntity<?> activarUsuario(
            @PathVariable Long id,
            HttpSession sesion) {

        if (!esAdministrador(sesion)) {
            return accesoDenegado();
        }

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of("mensaje", "El usuario no existe."));
        }

        if (usuario.isActivo()) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "La cuenta ya está activa."));
        }

        usuario.setActivo(true);
        usuarioRepository.save(usuario);

        return ResponseEntity.ok(
                Map.of("mensaje",
                        "La cuenta se reactivó correctamente."));
    }

    // ==========================================
    // ESTADÍSTICAS GENERALES
    // ==========================================

    @GetMapping("/estadisticas")
    public ResponseEntity<?> obtenerEstadisticas(HttpSession sesion) {

        if (!esAdministrador(sesion)) {
            return accesoDenegado();
        }

        long total = usuarioRepository.count();
        long activos = usuarioRepository.countByActivoTrue();
        long desactivados = usuarioRepository.countByActivoFalse();
        long administradores =
                usuarioRepository.countByRolIgnoreCase("ADMIN");

        return ResponseEntity.ok(
                Map.of(
                        "totalUsuarios", total,
                        "usuariosActivos", activos,
                        "usuariosDesactivados", desactivados,
                        "administradores", administradores
                ));
    }
}

package com.example.servicioautenticacion;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RegistroEmocionalRepository
        extends JpaRepository<RegistroEmocional, Long> {

    // Consulta anterior: conserva el historial existente.
    List<RegistroEmocional> findByNombreUsuarioOrderByIdDesc(
            String nombreUsuario);

    // Consulta nueva: utiliza la relación formal.
    List<RegistroEmocional> findByUsuario_UsuarioOrderByIdDesc(
            String usuario);
}

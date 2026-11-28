package com.example.servicioautenticacion;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReflexionRepository
        extends JpaRepository<Reflexion, Long> {

    // Consulta anterior: conserva las reflexiones existentes.
    List<Reflexion> findByNombreUsuarioOrderByFechaDesc(
            String nombreUsuario);

    // Consulta nueva: utiliza la relación formal.
    List<Reflexion> findByUsuario_UsuarioOrderByFechaDesc(
            String usuario);
} 

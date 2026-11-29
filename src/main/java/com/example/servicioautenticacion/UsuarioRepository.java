
package com.example.servicioautenticacion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuario(String usuario);

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByUsuario(String usuario);

    boolean existsByCorreo(String correo);

    @Query("""
        SELECT u
        FROM Usuario u
        WHERE LOWER(u.usuario) LIKE LOWER(CONCAT('%', :busqueda, '%'))
           OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        ORDER BY u.id ASC
    """)
    List<Usuario> buscarUsuarios(@Param("busqueda") String busqueda);

    List<Usuario> findByActivoTrueOrderByIdAsc();

    List<Usuario> findByActivoFalseOrderByIdAsc();

    List<Usuario> findByActivoOrderByIdAsc(boolean activo);

    List<Usuario> findByRolIgnoreCaseOrderByIdAsc(String rol);

    Optional<Usuario> findById(Long id);

    long countByActivoTrue();

    long countByActivoFalse();

    long countByRolIgnoreCase(String rol);
}

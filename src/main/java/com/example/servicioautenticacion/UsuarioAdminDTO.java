
package com.example.servicioautenticacion;

public class UsuarioAdminDTO {

    private Long id;
    private String usuario;
    private String correo;
    private String rol;
    private boolean activo;

    public UsuarioAdminDTO(
            Long id,
            String usuario,
            String correo,
            String rol,
            boolean activo) {

        this.id = id;
        this.usuario = usuario;
        this.correo = correo;
        this.rol = rol;
        this.activo = activo;
    }

    public Long getId() {
        return id;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getCorreo() {
        return correo;
    }

    public String getRol() {
        return rol;
    }

    public boolean isActivo() {
        return activo;
    }
}

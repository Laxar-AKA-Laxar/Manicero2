package com.manicero.usuarios.dto;

import com.manicero.usuarios.model.Usuario;

public record UsuarioResponse(
        Long id,
        String nombre,
        String alias,
        String correo,
        String telefono,
        String direccion,
        String rol
) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getAlias(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getDireccion(),
                usuario.getRol()
        );
    }
}
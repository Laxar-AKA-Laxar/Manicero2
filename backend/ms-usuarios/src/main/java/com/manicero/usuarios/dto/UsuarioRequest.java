package com.manicero.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,

        @NotBlank(message = "El alias es obligatorio")
        @Size(min = 3, max = 30, message = "El alias debe tener entre 3 y 30 caracteres")
        String alias,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        String correo,

        String telefono,

        String direccion,

        @Size(min = 6, message = "La clave debe tener al menos 6 caracteres")
        String clave,

        String rol
) {
}
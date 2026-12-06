package com.superinter.usuario.dto;

import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Datos públicos de un usuario. No incluye la contraseña ni su hash (RNF-03): esta es la
 * única representación de un usuario que sale por la API.
 */
@Schema(description = "Datos públicos de un usuario")
public record UsuarioResponse(
        @Schema(description = "Id del usuario", example = "1")
        Integer idUsuario,
        @Schema(description = "Nombre completo", example = "Ana Pérez")
        String nombre,
        @Schema(description = "Correo con el que inicia sesión", example = "ana.perez@ejemplo.com")
        String correo,
        @Schema(description = "Rol que define sus permisos", example = "CAJERO")
        Rol rol) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getIdUsuario(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol());
    }
}

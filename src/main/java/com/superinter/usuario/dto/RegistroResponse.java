package com.superinter.usuario.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Respuesta del registro: un mensaje de confirmación y los datos públicos del usuario creado.
 */
@Schema(description = "Resultado del registro")
public record RegistroResponse(
        @Schema(description = "Confirmación", example = "Usuario registrado correctamente")
        String mensaje,
        @Schema(description = "Usuario creado")
        UsuarioResponse usuario) {

    public static final String MENSAJE_EXITO = "Usuario registrado correctamente";

    public static RegistroResponse exitoso(UsuarioResponse usuario) {
        return new RegistroResponse(MENSAJE_EXITO, usuario);
    }
}

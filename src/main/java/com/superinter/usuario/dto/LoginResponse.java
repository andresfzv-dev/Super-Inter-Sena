package com.superinter.usuario.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Respuesta de un inicio de sesión correcto.
 *
 * @param mensaje   confirmación pedida por la evidencia: "Autenticación satisfactoria"
 * @param token     JWT que el cliente envía en la cabecera {@code Authorization}
 * @param tipoToken esquema de la cabecera: {@code Authorization: Bearer <token>}
 * @param expiraEn  segundos de vida del token desde su emisión
 * @param usuario   datos públicos del usuario autenticado
 */
@Schema(description = "Resultado del inicio de sesión")
public record LoginResponse(
        @Schema(description = "Confirmación", example = "Autenticación satisfactoria")
        String mensaje,
        @Schema(description = "Token JWT para la cabecera Authorization")
        String token,
        @Schema(description = "Esquema de la cabecera Authorization", example = "Bearer")
        String tipoToken,
        @Schema(description = "Segundos de vigencia del token", example = "3600")
        long expiraEn,
        @Schema(description = "Usuario autenticado")
        UsuarioResponse usuario) {

    public static final String MENSAJE_EXITO = "Autenticación satisfactoria";
    public static final String TIPO_TOKEN = "Bearer";

    public static LoginResponse exitoso(String token, long expiraEn, UsuarioResponse usuario) {
        return new LoginResponse(MENSAJE_EXITO, token, TIPO_TOKEN, expiraEn, usuario);
    }
}

package com.superinter.usuario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Credenciales del inicio de sesión: el correo es el nombre de usuario (RNF-01).
 *
 * <p>Solo se exige que los campos no estén vacíos. Las reglas de formato y longitud son del
 * registro; aquí no se aplican para no responder 400 con detalles que ayuden a adivinar
 * credenciales: cualquier dato incorrecto termina en el mismo 401.
 */
@Schema(description = "Credenciales de inicio de sesión")
public record LoginRequest(

        @Schema(description = "Correo registrado", example = "ana.perez@ejemplo.com")
        @NotBlank(message = "El correo es obligatorio")
        String correo,

        @Schema(description = "Contraseña", example = "Clave-Segura-2026")
        @NotBlank(message = "La contraseña es obligatoria")
        String contrasena) {

    /** Normaliza el correo con la misma regla del registro para encontrar al usuario. */
    public LoginRequest {
        correo = RegistroRequest.normalizarCorreo(correo);
    }
}

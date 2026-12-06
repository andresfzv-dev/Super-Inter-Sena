package com.superinter.venta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motivo de la anulación de una venta (RF-10).
 */
@Schema(description = "Anulación de una venta")
public record AnulacionRequest(

        @Schema(description = "Motivo de la anulación", example = "Error en la cantidad digitada")
        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 255, message = "El motivo no puede superar 255 caracteres")
        String motivo) {

    public AnulacionRequest {
        motivo = motivo == null ? null : motivo.strip();
    }
}

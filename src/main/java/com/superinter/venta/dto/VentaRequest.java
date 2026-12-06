package com.superinter.venta.dto;

import java.util.List;

import com.superinter.common.validation.ProductosSinRepetir;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Datos de una venta. El usuario se toma del token y la fecha la asigna la base de datos, para
 * que el cliente no pueda registrar ventas a nombre de otro ni en otra fecha.
 */
@Schema(description = "Venta por registrar")
public record VentaRequest(

        @Schema(description = "Productos vendidos, sin repetir")
        @NotEmpty(message = "La venta debe tener al menos una línea")
        @ProductosSinRepetir
        List<@NotNull(message = "La línea no puede ser nula") @Valid LineaVentaRequest> lineas) {
}

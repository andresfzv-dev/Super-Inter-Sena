package com.superinter.venta.dto;

import com.superinter.common.validation.LineaDeProducto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Línea de una venta. No tiene precio: se usa el del producto (RF-11), para que el cliente no
 * pueda alterar el valor de la venta.
 */
@Schema(description = "Producto vendido")
public record LineaVentaRequest(

        @Schema(description = "Id del producto", example = "1")
        @NotNull(message = "El producto es obligatorio")
        @Positive(message = "El producto debe ser un identificador válido")
        Integer idProducto,

        @Schema(description = "Unidades vendidas", example = "2")
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor que cero")
        Integer cantidad) implements LineaDeProducto {
}

package com.superinter.compra.dto;

import java.math.BigDecimal;

import com.superinter.common.validation.LineaDeProducto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Línea de una compra. Las validaciones reflejan las restricciones de detalle_compras.
 */
@Schema(description = "Producto recibido en la compra")
public record LineaCompraRequest(

        @Schema(description = "Id del producto", example = "1")
        @NotNull(message = "El producto es obligatorio")
        @Positive(message = "El producto debe ser un identificador válido")
        Integer idProducto,

        @Schema(description = "Unidades recibidas", example = "10")
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor que cero")
        Integer cantidad,

        @Schema(description = "Costo unitario en pesos", example = "3200.00")
        @NotNull(message = "El precio es obligatorio")
        @PositiveOrZero(message = "El precio no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El precio admite máximo 10 dígitos enteros y 2 decimales")
        BigDecimal precio) implements LineaDeProducto {
}

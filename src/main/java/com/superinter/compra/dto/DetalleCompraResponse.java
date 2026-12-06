package com.superinter.compra.dto;

import java.math.BigDecimal;

import com.superinter.compra.domain.DetalleCompra;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Línea de una compra en las respuestas de la API.
 */
@Schema(description = "Línea de una compra")
public record DetalleCompraResponse(
        @Schema(description = "Id del producto", example = "1")
        Integer idProducto,
        @Schema(description = "Código del producto", example = "7701234567890")
        String codigo,
        @Schema(description = "Nombre del producto", example = "Arroz Diana 1kg")
        String nombre,
        @Schema(description = "Unidades recibidas", example = "10")
        Integer cantidad,
        @Schema(description = "Costo unitario en pesos", example = "3200.00")
        BigDecimal precio,
        @Schema(description = "Cantidad por precio", example = "32000.00")
        BigDecimal subtotal) {

    public static DetalleCompraResponse desde(DetalleCompra detalle) {
        return new DetalleCompraResponse(
                detalle.getIdProducto(),
                detalle.getCodigoProducto(),
                detalle.getNombreProducto(),
                detalle.getCantidad(),
                detalle.getPrecio(),
                detalle.calcularSubtotal());
    }
}

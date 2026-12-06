package com.superinter.venta.dto;

import java.math.BigDecimal;

import com.superinter.venta.domain.DetalleVenta;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Línea de una venta en las respuestas de la API.
 */
@Schema(description = "Línea de una venta")
public record DetalleVentaResponse(
        @Schema(description = "Id del producto", example = "1")
        Integer idProducto,
        @Schema(description = "Código del producto", example = "7701234567890")
        String codigo,
        @Schema(description = "Nombre del producto", example = "Arroz Diana 1kg")
        String nombre,
        @Schema(description = "Unidades vendidas", example = "2")
        Integer cantidad,
        @Schema(description = "Precio unitario al momento de la venta", example = "4500.00")
        BigDecimal precio,
        @Schema(description = "Cantidad por precio", example = "9000.00")
        BigDecimal subtotal) {

    public static DetalleVentaResponse desde(DetalleVenta detalle) {
        return new DetalleVentaResponse(
                detalle.getIdProducto(),
                detalle.getCodigoProducto(),
                detalle.getNombreProducto(),
                detalle.getCantidad(),
                detalle.getPrecio(),
                detalle.calcularSubtotal());
    }
}

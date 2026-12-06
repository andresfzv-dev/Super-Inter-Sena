package com.superinter.compra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.superinter.compra.domain.Compra;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Compra con su detalle y su total en las respuestas de la API.
 */
@Schema(description = "Compra con su detalle")
public record CompraResponse(
        @Schema(description = "Id de la compra", example = "1")
        Integer idCompra,
        @Schema(description = "Fecha de la entrada", example = "2026-12-06")
        LocalDate fecha,
        @Schema(description = "Id del proveedor", example = "1")
        Integer idProveedor,
        @Schema(description = "Nombre del proveedor", example = "Distribuidora Andina")
        String nombreProveedor,
        @Schema(description = "Productos recibidos")
        List<DetalleCompraResponse> detalles,
        @Schema(description = "Suma de los subtotales", example = "32000.00")
        BigDecimal total) {

    public static CompraResponse desde(Compra compra) {
        return new CompraResponse(
                compra.getIdCompra(),
                compra.getFecha(),
                compra.getIdProveedor(),
                compra.getNombreProveedor(),
                compra.getDetalles().stream().map(DetalleCompraResponse::desde).toList(),
                compra.calcularTotal());
    }
}

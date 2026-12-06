package com.superinter.reporte.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Producto en los reportes de inventario (RF-03, RF-21, RF-22).
 */
@Schema(description = "Producto que requiere atención")
public record ProductoReporteResponse(
        @Schema(description = "Id del producto", example = "1")
        Integer idProducto,
        @Schema(description = "Código del producto", example = "7701234567890")
        String codigo,
        @Schema(description = "Nombre del producto", example = "Arroz Diana 1kg")
        String nombre,
        @Schema(description = "Nombre de la categoría", example = "Granos")
        String categoria,
        @Schema(description = "Unidades disponibles", example = "3")
        Integer stock,
        @Schema(description = "Fecha de vencimiento; nula si el producto no vence", example = "2026-12-20")
        LocalDate fechaVencimiento) {
}

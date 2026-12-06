package com.superinter.reporte.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resumen de las ventas de un día (RF-12).
 */
@Schema(description = "Resumen de las ventas de un día")
public record VentasDiariasResponse(
        @Schema(description = "Día del reporte", example = "2026-12-06")
        LocalDate fecha,
        @Schema(description = "Ventas vigentes del día", example = "12")
        int ventasRegistradas,
        @Schema(description = "Ventas de ese día que fueron anuladas", example = "1")
        int ventasAnuladas,
        @Schema(description = "Total vendido en pesos, sin las anuladas", example = "185000.00")
        BigDecimal totalVendido) {
}

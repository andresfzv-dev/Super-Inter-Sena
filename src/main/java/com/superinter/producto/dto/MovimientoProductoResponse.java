package com.superinter.producto.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.superinter.producto.domain.TipoMovimiento;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Movimiento de un producto en su historial (RF-05, RF-26).
 */
@Schema(description = "Movimiento de inventario de un producto")
public record MovimientoProductoResponse(
        @Schema(description = "COMPRA y ANULACION suman al stock; VENTA resta", example = "VENTA")
        TipoMovimiento tipo,
        @Schema(description = "Fecha del movimiento", example = "2026-12-06")
        LocalDate fecha,
        @Schema(description = "Unidades del movimiento", example = "2")
        Integer cantidad,
        @Schema(description = "Costo unitario en compras; precio unitario en ventas y anulaciones",
                example = "4500.00")
        BigDecimal precio,
        @Schema(description = "Id de la compra o de la venta", example = "1")
        Integer referencia) {
}

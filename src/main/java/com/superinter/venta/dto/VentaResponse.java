package com.superinter.venta.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.domain.Venta;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Venta con su detalle y su total en las respuestas de la API.
 */
@Schema(description = "Venta con su detalle")
public record VentaResponse(
        @Schema(description = "Id de la venta", example = "1")
        Integer idVenta,
        @Schema(description = "Fecha de la venta", example = "2026-12-06")
        LocalDate fecha,
        @Schema(description = "Estado de la venta", example = "REGISTRADA")
        EstadoVenta estado,
        @Schema(description = "Id del usuario que registró la venta", example = "1")
        Integer idUsuario,
        @Schema(description = "Nombre del usuario que registró la venta", example = "Ana Pérez")
        String nombreUsuario,
        @Schema(description = "Productos vendidos")
        List<DetalleVentaResponse> detalles,
        @Schema(description = "Suma de los subtotales", example = "9000.00")
        BigDecimal total,
        @Schema(description = "Momento de la anulación en UTC; nulo si no está anulada",
                example = "2026-12-06T20:15:30Z")
        Instant fechaAnulacion,
        @Schema(description = "Motivo de la anulación; nulo si no está anulada",
                example = "Error en la cantidad digitada")
        String motivoAnulacion,
        @Schema(description = "Id del usuario que anuló la venta; nulo si no está anulada", example = "2")
        Integer idUsuarioAnulacion) {

    public static VentaResponse desde(Venta venta) {
        return new VentaResponse(
                venta.getIdVenta(),
                venta.getFecha(),
                venta.getEstado(),
                venta.getIdUsuario(),
                venta.getNombreUsuario(),
                venta.getDetalles().stream().map(DetalleVentaResponse::desde).toList(),
                venta.calcularTotal(),
                venta.getFechaAnulacion(),
                venta.getMotivoAnulacion(),
                venta.getIdUsuarioAnulacion());
    }
}

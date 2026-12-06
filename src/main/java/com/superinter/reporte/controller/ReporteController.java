package com.superinter.reporte.controller;

import java.time.LocalDate;
import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.reporte.dto.ProductoReporteResponse;
import com.superinter.reporte.dto.VentasDiariasResponse;
import com.superinter.reporte.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de reportes (solo lectura).
 */
@Tag(name = "Reportes", description = "Ventas del día, stock bajo y próximos vencimientos")
@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
public class ReporteController {

    /** Valor provisional mientras no exista la configuración de stock mínimo (RF-19). */
    private static final String UMBRAL_POR_DEFECTO = "5";
    private static final String DIAS_POR_DEFECTO = "30";

    private final ReporteService reporteService;

    @Operation(summary = "Ventas del día",
            description = "RF-12 y RF-18. Las anuladas se cuentan en el día de la venta y no suman al total. "
                    + "Roles: ADMINISTRADOR, GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen del día"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping("/ventas-diarias")
    public VentasDiariasResponse ventasDiarias(
            @Parameter(description = "Día del reporte (aaaa-mm-dd); hoy por defecto", example = "2026-12-06")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return reporteService.ventasDiarias(fecha);
    }

    @Operation(summary = "Productos con stock bajo",
            description = "RF-03 y RF-22. Incluye los agotados. El umbral 5 es provisional mientras no exista la "
                    + "configuración de stock mínimo de RF-19. Roles: ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos, del menor al mayor stock"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping("/stock-bajo")
    public List<ProductoReporteResponse> stockBajo(
            @Parameter(description = "Stock máximo para considerarlo bajo, incluido", example = "5")
            @RequestParam(defaultValue = UMBRAL_POR_DEFECTO)
            @Min(value = 0, message = "El umbral no puede ser negativo") int umbral) {
        return reporteService.stockBajo(umbral);
    }

    @Operation(summary = "Productos próximos a vencer",
            description = "RF-21. Desde hoy hasta dentro de los días indicados; no incluye los ya vencidos. "
                    + "Roles: ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos, del vencimiento más cercano al más lejano"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping("/proximos-a-vencer")
    public List<ProductoReporteResponse> proximosAVencer(
            @Parameter(description = "Días desde hoy, entre 0 y 3650", example = "30")
            @RequestParam(defaultValue = DIAS_POR_DEFECTO)
            @Min(value = 0, message = "Los días no pueden ser negativos")
            // Sin límite, un número muy grande superaría la fecha máxima de PostgreSQL.
            @Max(value = 3650, message = "Los días no pueden superar 3650") int dias) {
        return reporteService.proximosAVencer(dias);
    }
}

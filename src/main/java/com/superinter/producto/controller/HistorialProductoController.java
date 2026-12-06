package com.superinter.producto.controller;

import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.producto.dto.MovimientoProductoResponse;
import com.superinter.producto.service.HistorialProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST del historial de movimientos de un producto.
 */
@Tag(name = "Productos")
@RestController
@RequestMapping("/api/productos/{idProducto}/historial")
@RequiredArgsConstructor
public class HistorialProductoController {

    private final HistorialProductoService historialService;

    @Operation(summary = "Consultar el historial de un producto",
            description = "RF-05 y RF-26. Compras, ventas y anulaciones, de la más antigua a la más reciente. No "
                    + "incluye el stock inicial ni las ediciones manuales del stock. "
                    + "Roles: ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movimientos; lista vacía si no tiene"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    @GetMapping
    public List<MovimientoProductoResponse> consultar(
            @Parameter(description = "Id del producto", example = "1") @PathVariable int idProducto) {
        return historialService.consultar(idProducto);
    }
}

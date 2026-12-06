package com.superinter.venta.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.usuario.service.TokenService;
import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.dto.AnulacionRequest;
import com.superinter.venta.dto.VentaRequest;
import com.superinter.venta.dto.VentaResponse;
import com.superinter.venta.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * API REST de ventas: registro, consulta y anulación.
 */
@Tag(name = "Ventas", description = "Registro, consulta y anulación de ventas")
@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaController {

    private final VentaService ventaService;
    private final TokenService tokenService;

    @Operation(summary = "Registrar una venta",
            description = "RF-07, RF-09 y RF-11. Usa el precio actual de cada producto y descuenta el stock en una "
                    + "sola transacción. El usuario se toma del token. Roles: ADMINISTRADOR, CAJERO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada; la cabecera Location trae su ruta"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "Un producto no existe"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente; no se guarda ninguna línea")
    })
    @PostMapping
    public ResponseEntity<VentaResponse> registrar(
            @Valid @RequestBody VentaRequest solicitud,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt token) {
        VentaResponse registrada = ventaService.registrar(tokenService.leerUsuario(token).idUsuario(), solicitud);

        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idVenta}")
                .buildAndExpand(registrada.idVenta())
                .toUri();

        return ResponseEntity.created(ubicacion).body(registrada);
    }

    @Operation(summary = "Listar las ventas",
            description = "RF-25. Los filtros son opcionales y se combinan. Roles: ADMINISTRADOR, GERENTE, CAJERO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ventas con su detalle, de la más reciente a la más antigua"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping
    public List<VentaResponse> buscar(
            @Parameter(description = "Fecha inicial, incluida (aaaa-mm-dd)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final, incluida (aaaa-mm-dd)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Estado de la venta", example = "REGISTRADA")
            @RequestParam(required = false) EstadoVenta estado) {
        return ventaService.buscar(desde, hasta, estado);
    }

    @Operation(summary = "Consultar una venta",
            description = "RF-07 y RF-11. Incluye el detalle y el total. Roles: ADMINISTRADOR, GERENTE, CAJERO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "La venta no existe")
    })
    @GetMapping("/{idVenta}")
    public VentaResponse obtenerPorId(
            @Parameter(description = "Id de la venta", example = "1") @PathVariable int idVenta) {
        return ventaService.obtenerPorId(idVenta);
    }

    @Operation(summary = "Anular una venta",
            description = "RF-10. Guarda el motivo, la fecha y el usuario, y devuelve el stock en una sola "
                    + "transacción. Roles: ADMINISTRADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta anulada"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "La venta no existe"),
            @ApiResponse(responseCode = "409", description = "La venta ya está anulada")
    })
    @PostMapping("/{idVenta}/anulacion")
    public VentaResponse anular(
            @Parameter(description = "Id de la venta", example = "1") @PathVariable int idVenta,
            @Valid @RequestBody AnulacionRequest solicitud,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt token) {
        return ventaService.anular(idVenta, tokenService.leerUsuario(token).idUsuario(), solicitud.motivo());
    }
}

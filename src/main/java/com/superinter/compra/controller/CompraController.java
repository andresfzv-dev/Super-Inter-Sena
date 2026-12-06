package com.superinter.compra.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.compra.dto.CompraRequest;
import com.superinter.compra.dto.CompraResponse;
import com.superinter.compra.service.CompraService;
import com.superinter.usuario.service.TokenService;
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
 * API REST de compras (entrada de mercancía).
 */
@Tag(name = "Compras", description = "Entrada de mercancía de los proveedores")
@RestController
@RequestMapping("/api/compras")
@RequiredArgsConstructor
public class CompraController {

    private final CompraService compraService;
    private final TokenService tokenService;

    @Operation(summary = "Registrar una entrada de mercancía",
            description = "RF-14 y RF-02. Guarda la compra y suma el stock en una sola transacción. "
                    + "Roles: ADMINISTRADOR, AUXILIAR_INVENTARIOS, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compra registrada; la cabecera Location trae su ruta"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El proveedor o un producto no existe"),
            @ApiResponse(responseCode = "409", description = "La cantidad supera el stock máximo, o el proveedor o "
                    + "un producto se eliminó durante el registro")
    })
    @PostMapping
    public ResponseEntity<CompraResponse> registrar(
            @Valid @RequestBody CompraRequest solicitud,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt token) {
        CompraResponse registrada = compraService.registrar(tokenService.leerUsuario(token).idUsuario(), solicitud);

        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idCompra}")
                .buildAndExpand(registrada.idCompra())
                .toUri();

        return ResponseEntity.created(ubicacion).body(registrada);
    }

    @Operation(summary = "Listar las compras",
            description = "RF-25. Los filtros son opcionales y se combinan. "
                    + "Roles: ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compras con su detalle, de la más reciente a la más antigua"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping
    public List<CompraResponse> buscar(
            @Parameter(description = "Fecha inicial, incluida (aaaa-mm-dd)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final, incluida (aaaa-mm-dd)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Id del proveedor", example = "1")
            @RequestParam(required = false) Integer idProveedor) {
        return compraService.buscar(desde, hasta, idProveedor);
    }

    @Operation(summary = "Consultar una compra",
            description = "RF-14. Incluye el detalle y el total. "
                    + "Roles: ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compra encontrada"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "La compra no existe")
    })
    @GetMapping("/{idCompra}")
    public CompraResponse obtenerPorId(
            @Parameter(description = "Id de la compra", example = "1") @PathVariable int idCompra) {
        return compraService.obtenerPorId(idCompra);
    }
}

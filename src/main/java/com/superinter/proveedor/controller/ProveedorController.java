package com.superinter.proveedor.controller;

import java.net.URI;
import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.proveedor.dto.ProveedorRequest;
import com.superinter.proveedor.dto.ProveedorResponse;
import com.superinter.proveedor.service.ProveedorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * API REST de proveedores. Usa el mismo {@link ProveedorService} de las pantallas JSP, así
 * que las reglas de negocio son las mismas en los dos canales.
 */
@Tag(name = "Proveedores", description = "Información de los proveedores")
@RestController
@RequestMapping("/api/proveedores")
@RequiredArgsConstructor
public class ProveedorController {

    private final ProveedorService proveedorService;

    @Operation(summary = "Registrar un proveedor",
            description = "RF-15. El nombre no se repite, sin distinguir mayúsculas. Roles: ADMINISTRADOR, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Proveedor registrado; la cabecera Location trae su ruta"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "409", description = "Ya existe un proveedor con ese nombre")
    })
    @PostMapping
    public ResponseEntity<ProveedorResponse> registrar(@Valid @RequestBody ProveedorRequest solicitud) {
        ProveedorResponse registrado = proveedorService.registrar(solicitud);

        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idProveedor}")
                .buildAndExpand(registrado.idProveedor())
                .toUri();

        return ResponseEntity.created(ubicacion).body(registrado);
    }

    @Operation(summary = "Listar o buscar proveedores",
            description = "RF-15 y RF-25. Roles: ADMINISTRADOR, GERENTE, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proveedores ordenados por nombre"),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping
    public List<ProveedorResponse> buscar(
            @Parameter(description = "Texto contenido en el nombre; sin él se listan todos", example = "andina")
            @RequestParam(required = false) String nombre) {
        return proveedorService.buscar(nombre);
    }

    @Operation(summary = "Consultar un proveedor",
            description = "RF-15. Roles: ADMINISTRADOR, GERENTE, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proveedor encontrado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El proveedor no existe")
    })
    @GetMapping("/{idProveedor}")
    public ProveedorResponse obtenerPorId(
            @Parameter(description = "Id del proveedor", example = "1") @PathVariable int idProveedor) {
        return proveedorService.obtenerPorId(idProveedor);
    }

    @Operation(summary = "Actualizar un proveedor",
            description = "RF-15. Reemplaza todos los datos. Roles: ADMINISTRADOR, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proveedor actualizado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El proveedor no existe"),
            @ApiResponse(responseCode = "409", description = "Otro proveedor ya tiene ese nombre")
    })
    @PutMapping("/{idProveedor}")
    public ProveedorResponse actualizar(
            @Parameter(description = "Id del proveedor", example = "1") @PathVariable int idProveedor,
            @Valid @RequestBody ProveedorRequest solicitud) {
        return proveedorService.actualizar(idProveedor, solicitud);
    }

    @Operation(summary = "Eliminar un proveedor",
            description = "RF-15. Roles: ADMINISTRADOR, COMPRAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Proveedor eliminado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El proveedor no existe"),
            @ApiResponse(responseCode = "409", description = "El proveedor tiene compras registradas")
    })
    @DeleteMapping("/{idProveedor}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Id del proveedor", example = "1") @PathVariable int idProveedor) {
        proveedorService.eliminar(idProveedor);
    }
}

package com.superinter.producto.controller;

import java.net.URI;
import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.producto.dto.ProductoRequest;
import com.superinter.producto.dto.ProductoResponse;
import com.superinter.producto.service.ProductoService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * API REST de gestión de productos: inserción, consulta, actualización y eliminación.
 */
@Tag(name = "Productos", description = "Inventario de productos")
@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    @Operation(summary = "Registrar un producto",
            description = "RF-01 y regla de negocio 1 (código único). Roles: ADMINISTRADOR, AUXILIAR_INVENTARIOS.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto registrado; la cabecera Location trae su ruta"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "La categoría no existe"),
            @ApiResponse(responseCode = "409", description = "Ya existe un producto con ese código")
    })
    @PostMapping
    public ResponseEntity<ProductoResponse> registrar(@Valid @RequestBody ProductoRequest solicitud) {
        ProductoResponse registrado = productoService.registrar(solicitud);

        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idProducto}")
                .buildAndExpand(registrado.idProducto())
                .toUri();

        return ResponseEntity.created(ubicacion).body(registrado);
    }

    @Operation(summary = "Listar los productos",
            description = "RF-04. Roles: todos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos ordenados por nombre"),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN)
    })
    @GetMapping
    public List<ProductoResponse> listarTodos() {
        return productoService.listarTodos();
    }

    @Operation(summary = "Consultar un producto",
            description = "RF-04. Roles: todos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    @GetMapping("/{idProducto}")
    public ProductoResponse obtenerPorId(
            @Parameter(description = "Id del producto", example = "1") @PathVariable int idProducto) {
        return productoService.obtenerPorId(idProducto);
    }

    @Operation(summary = "Actualizar un producto",
            description = "RF-01. Reemplaza todos los datos, incluido el stock. Roles: ADMINISTRADOR, AUXILIAR_INVENTARIOS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El producto o la categoría no existe"),
            @ApiResponse(responseCode = "409", description = "Otro producto ya tiene ese código")
    })
    @PutMapping("/{idProducto}")
    public ProductoResponse actualizar(
            @Parameter(description = "Id del producto", example = "1") @PathVariable int idProducto,
            @Valid @RequestBody ProductoRequest solicitud) {
        return productoService.actualizar(idProducto, solicitud);
    }

    @Operation(summary = "Eliminar un producto",
            description = "RF-01. Roles: ADMINISTRADOR, AUXILIAR_INVENTARIOS.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El producto no existe"),
            @ApiResponse(responseCode = "409", description = "El producto tiene ventas o compras registradas")
    })
    @DeleteMapping("/{idProducto}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Id del producto", example = "1") @PathVariable int idProducto) {
        productoService.eliminar(idProducto);
    }
}
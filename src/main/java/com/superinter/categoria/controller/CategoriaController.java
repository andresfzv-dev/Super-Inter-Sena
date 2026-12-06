package com.superinter.categoria.controller;

import java.util.List;

import com.superinter.categoria.dto.CategoriaResponse;
import com.superinter.categoria.service.CategoriaService;
import com.superinter.common.openapi.RespuestasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de categorías (solo lectura).
 */
@Tag(name = "Categorías", description = "Categorías de los productos (solo lectura)")
@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Listar las categorías",
            description = "RF-01 y RF-25: clasificación de los productos. Roles: todos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categorías ordenadas por nombre"),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN)
    })
    @GetMapping
    public List<CategoriaResponse> listarTodas() {
        return categoriaService.listarTodas();
    }
}
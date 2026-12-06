package com.superinter.categoria.dto;

import com.superinter.categoria.domain.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representación de una categoría en las respuestas de la API.
 */
@Schema(description = "Categoría de productos")
public record CategoriaResponse(
        @Schema(description = "Id de la categoría", example = "1")
        Integer idCategoria,
        @Schema(description = "Nombre de la categoría", example = "Granos")
        String nombre) {

    public static CategoriaResponse desde(Categoria categoria) {
        return new CategoriaResponse(categoria.getIdCategoria(), categoria.getNombre());
    }
}
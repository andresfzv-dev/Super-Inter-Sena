package com.superinter.producto.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.superinter.categoria.dto.CategoriaResponse;
import com.superinter.producto.domain.Producto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representación de un producto en las respuestas de la API.
 */
@Schema(description = "Producto del inventario")
public record ProductoResponse(
        @Schema(description = "Id del producto", example = "1")
        Integer idProducto,
        @Schema(description = "Código o SKU único del producto", example = "7701234567890")
        String codigo,
        @Schema(description = "Nombre del producto", example = "Arroz Diana 1kg")
        String nombre,
        @Schema(description = "Precio de venta en pesos", example = "4500.00")
        BigDecimal precio,
        @Schema(description = "Unidades disponibles", example = "20")
        Integer stock,
        @Schema(description = "Fecha de vencimiento (aaaa-mm-dd); opcional", example = "2027-03-15")
        LocalDate fechaVencimiento,
        @Schema(description = "Categoría del producto")
        CategoriaResponse categoria) {

    public static ProductoResponse desde(Producto producto) {
        return new ProductoResponse(
                producto.getIdProducto(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getFechaVencimiento(),
                CategoriaResponse.desde(producto.getCategoria()));
    }
}
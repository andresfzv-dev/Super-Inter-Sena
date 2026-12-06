package com.superinter.producto.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.superinter.categoria.domain.Categoria;
import com.superinter.producto.domain.Producto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para registrar o actualizar un producto.
 * Las validaciones reflejan las restricciones de la tabla productos.
 */
@Schema(description = "Datos para registrar o actualizar un producto")
public record ProductoRequest(

        @Schema(description = "Código o SKU único del producto", example = "7701234567890")
        @NotBlank(message = "El código es obligatorio")
        @Size(max = 50, message = "El código no puede superar 50 caracteres")
        String codigo,

        @Schema(description = "Nombre del producto", example = "Arroz Diana 1kg")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
        String nombre,

        @Schema(description = "Precio de venta en pesos", example = "4500.00")
        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "El precio admite máximo 10 dígitos enteros y 2 decimales")
        BigDecimal precio,

        @Schema(description = "Unidades disponibles", example = "20")
        @NotNull(message = "El stock es obligatorio")
        @PositiveOrZero(message = "El stock no puede ser negativo")
        Integer stock,

        @Schema(description = "Fecha de vencimiento (aaaa-mm-dd); opcional", example = "2027-03-15")
        LocalDate fechaVencimiento,

        @Schema(description = "Id de la categoría", example = "1")
        @NotNull(message = "La categoría es obligatoria")
        @Positive(message = "La categoría debe ser un identificador válido")
        Integer idCategoria) {

    /**
     * Constructor compacto: elimina los espacios al inicio y al final de los textos
     * para que " 770 " y "770" se consideren el mismo código.
     */
    public ProductoRequest {
        codigo = recortar(codigo);
        nombre = recortar(nombre);
    }

    public Producto aProducto(Categoria categoria) {
        return Producto.builder()
                .codigo(codigo)
                .nombre(nombre)
                .precio(precio)
                .stock(stock)
                .fechaVencimiento(fechaVencimiento)
                .categoria(categoria)
                .build();
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.strip();
    }
}
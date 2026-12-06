package com.superinter.compra.dto;

import java.util.List;

import com.superinter.common.validation.ProductosSinRepetir;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Datos de una entrada de mercancía. La fecha la asigna la base de datos.
 */
@Schema(description = "Entrada de mercancía de un proveedor")
public record CompraRequest(

        @Schema(description = "Id del proveedor", example = "1")
        @NotNull(message = "El proveedor es obligatorio")
        @Positive(message = "El proveedor debe ser un identificador válido")
        Integer idProveedor,

        @Schema(description = "Productos recibidos, sin repetir")
        @NotEmpty(message = "La compra debe tener al menos una línea")
        @ProductosSinRepetir
        List<@NotNull(message = "La línea no puede ser nula") @Valid LineaCompraRequest> lineas) {
}

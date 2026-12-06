package com.superinter.venta.domain;

import java.math.BigDecimal;

import lombok.Builder;
import lombok.Getter;

/**
 * Línea de una venta (clase DetalleVenta del diagrama de clases).
 */
@Getter
@Builder
public class DetalleVenta {

    private final Integer idProducto;
    private final String codigoProducto;
    private final String nombreProducto;
    private final Integer cantidad;
    /** Precio del producto al momento de la venta; no cambia si luego se edita el producto. */
    private final BigDecimal precio;

    public BigDecimal calcularSubtotal() {
        return precio.multiply(BigDecimal.valueOf(cantidad));
    }
}

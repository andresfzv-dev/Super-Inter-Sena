package com.superinter.compra.domain;

import java.math.BigDecimal;

import lombok.Builder;
import lombok.Getter;

/**
 * Línea de una compra (clase DetalleCompra del diagrama de clases).
 */
@Getter
@Builder
public class DetalleCompra {

    private final Integer idProducto;
    private final String codigoProducto;
    private final String nombreProducto;
    private final Integer cantidad;
    /** Costo unitario pagado al proveedor; no es el precio de venta del producto. */
    private final BigDecimal precio;

    public BigDecimal calcularSubtotal() {
        return precio.multiply(BigDecimal.valueOf(cantidad));
    }
}

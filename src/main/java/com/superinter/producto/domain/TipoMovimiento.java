package com.superinter.producto.domain;

/**
 * Tipo de movimiento de inventario en el historial de un producto (RF-05, RF-26).
 *
 * <p>La anulación es un movimiento propio porque devuelve unidades al stock. Si solo
 * apareciera la venta, el historial no explicaría el stock actual.
 */
public enum TipoMovimiento {
    COMPRA,
    VENTA,
    ANULACION
}

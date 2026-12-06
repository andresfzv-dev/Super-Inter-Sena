package com.superinter.common.validation;

/**
 * Línea de una venta o de una compra. Permite que {@link ProductosSinRepetir} valide las dos
 * sin que common dependa de esos módulos.
 */
public interface LineaDeProducto {

    Integer idProducto();
}

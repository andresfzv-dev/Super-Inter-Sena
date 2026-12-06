package com.superinter.compra.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import lombok.Builder;
import lombok.Getter;

/**
 * Entrada de mercancía de un proveedor (RF-14). El modelo tiene una sola tabla de compras,
 * así que representa la recepción y no un pedido pendiente (RF-13).
 *
 * <p>Es inmutable. El total no se guarda: se calcula del detalle, para que no pueda quedar
 * distinto de la suma de sus líneas.
 */
@Getter
@Builder(toBuilder = true)
public class Compra {

    private final Integer idCompra;
    private final LocalDate fecha;
    private final Integer idProveedor;
    private final String nombreProveedor;
    private final List<DetalleCompra> detalles;

    public BigDecimal calcularTotal() {
        return detalles.stream()
                .map(DetalleCompra::calcularSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

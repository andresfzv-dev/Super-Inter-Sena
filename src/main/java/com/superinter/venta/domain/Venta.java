package com.superinter.venta.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import lombok.Builder;
import lombok.Getter;

/**
 * Venta con su detalle (clase Venta del diagrama de clases; RF-07, RF-10).
 *
 * <p>Es inmutable. El total no se guarda: se calcula del detalle, para que no pueda quedar
 * distinto de la suma de sus líneas. Los datos de anulación son nulos mientras la venta esté
 * registrada.
 */
@Getter
@Builder(toBuilder = true)
public class Venta {

    private final Integer idVenta;
    private final LocalDate fecha;
    private final EstadoVenta estado;
    private final Integer idUsuario;
    private final String nombreUsuario;
    private final List<DetalleVenta> detalles;
    private final Instant fechaAnulacion;
    private final String motivoAnulacion;
    private final Integer idUsuarioAnulacion;

    public BigDecimal calcularTotal() {
        return detalles.stream()
                .map(DetalleVenta::calcularSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

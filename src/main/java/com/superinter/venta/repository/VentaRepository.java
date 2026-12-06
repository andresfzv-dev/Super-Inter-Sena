package com.superinter.venta.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.domain.Venta;

/**
 * Operaciones de acceso a datos de las ventas. No hay eliminación: una venta se anula.
 */
public interface VentaRepository {

    /**
     * Inserta la cabecera y el detalle. Son varias sentencias, así que debe llamarse dentro de
     * una transacción.
     *
     * @return el id de la venta
     */
    int guardar(Venta venta);

    Optional<Venta> buscarPorId(int idVenta);

    /**
     * Busca ventas con su detalle, de la más reciente a la más antigua. Los filtros nulos se
     * ignoran y las dos fechas se incluyen en el rango.
     */
    List<Venta> buscar(LocalDate desde, LocalDate hasta, EstadoVenta estado);

    /**
     * Marca la venta como anulada solo si está registrada, en una sola sentencia.
     *
     * @return {@code false} si la venta no existe o ya estaba anulada
     */
    boolean anular(int idVenta, String motivo, int idUsuarioAnulacion);
}

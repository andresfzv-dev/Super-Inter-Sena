package com.superinter.compra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.superinter.compra.domain.Compra;

/**
 * Operaciones de acceso a datos de las compras. No hay actualización ni eliminación: una
 * entrada de mercancía registrada se conserva.
 */
public interface CompraRepository {

    /**
     * Inserta la cabecera y el detalle. Son varias sentencias, así que debe llamarse dentro de
     * una transacción.
     *
     * @return la compra con el id y la fecha que asignó la base de datos
     */
    Compra guardar(Compra compra);

    Optional<Compra> buscarPorId(int idCompra);

    /**
     * Busca compras con su detalle, de la más reciente a la más antigua. Los filtros nulos se
     * ignoran y las dos fechas se incluyen en el rango.
     */
    List<Compra> buscar(LocalDate desde, LocalDate hasta, Integer idProveedor);
}

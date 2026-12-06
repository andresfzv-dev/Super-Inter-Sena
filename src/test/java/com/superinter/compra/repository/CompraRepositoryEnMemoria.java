package com.superinter.compra.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.superinter.compra.domain.Compra;

/**
 * Implementación en memoria para pruebas unitarias, sin base de datos.
 * No aplica los filtros: se prueban contra PostgreSQL en JdbcCompraRepositoryTest.
 */
public class CompraRepositoryEnMemoria implements CompraRepository {

    private final List<Compra> compras = new ArrayList<>();

    @Override
    public Compra guardar(Compra compra) {
        Compra guardada = compra.toBuilder().idCompra(compras.size() + 1).fecha(LocalDate.now()).build();
        compras.add(guardada);
        return guardada;
    }

    @Override
    public Optional<Compra> buscarPorId(int idCompra) {
        return compras.stream().filter(compra -> compra.getIdCompra() == idCompra).findFirst();
    }

    @Override
    public List<Compra> buscar(LocalDate desde, LocalDate hasta, Integer idProveedor) {
        return List.copyOf(compras);
    }
}

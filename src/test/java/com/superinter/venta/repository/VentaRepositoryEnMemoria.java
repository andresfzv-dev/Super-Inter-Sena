package com.superinter.venta.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.domain.Venta;

/**
 * Implementación en memoria para pruebas unitarias, sin base de datos.
 * No aplica los filtros: se prueban contra PostgreSQL en JdbcVentaRepositoryTest.
 */
public class VentaRepositoryEnMemoria implements VentaRepository {

    private final Map<Integer, Venta> ventas = new LinkedHashMap<>();

    @Override
    public int guardar(Venta venta) {
        int idVenta = ventas.size() + 1;
        ventas.put(idVenta, venta.toBuilder()
                .idVenta(idVenta)
                .fecha(LocalDate.now())
                .estado(EstadoVenta.REGISTRADA)
                .build());
        return idVenta;
    }

    @Override
    public Optional<Venta> buscarPorId(int idVenta) {
        return Optional.ofNullable(ventas.get(idVenta));
    }

    @Override
    public List<Venta> buscar(LocalDate desde, LocalDate hasta, EstadoVenta estado) {
        return List.copyOf(ventas.values());
    }

    @Override
    public boolean anular(int idVenta, String motivo, int idUsuarioAnulacion) {
        Venta venta = ventas.get(idVenta);
        if (venta == null || venta.getEstado() == EstadoVenta.ANULADA) {
            return false;
        }
        ventas.put(idVenta, venta.toBuilder()
                .estado(EstadoVenta.ANULADA)
                .fechaAnulacion(Instant.now())
                .motivoAnulacion(motivo)
                .idUsuarioAnulacion(idUsuarioAnulacion)
                .build());
        return true;
    }
}

package com.superinter.producto.service;

import java.util.List;

import com.superinter.producto.dto.MovimientoProductoResponse;
import com.superinter.producto.repository.JdbcHistorialProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Historial de movimientos de un producto (RF-05, RF-26).
 */
@Service
@RequiredArgsConstructor
public class HistorialProductoService {

    private final ProductoService productoService;
    private final JdbcHistorialProductoRepository historialRepository;

    public List<MovimientoProductoResponse> consultar(int idProducto) {
        // Distingue un producto inexistente (404) de uno sin movimientos (lista vacía).
        productoService.obtenerPorId(idProducto);
        return historialRepository.consultar(idProducto);
    }
}

package com.superinter.compra.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.superinter.common.exception.RecursoNoEncontradoException;
import com.superinter.compra.domain.Compra;
import com.superinter.compra.domain.DetalleCompra;
import com.superinter.compra.dto.CompraRequest;
import com.superinter.compra.dto.CompraResponse;
import com.superinter.compra.dto.LineaCompraRequest;
import com.superinter.compra.repository.CompraRepository;
import com.superinter.producto.dto.ProductoResponse;
import com.superinter.producto.service.ProductoService;
import com.superinter.proveedor.dto.ProveedorResponse;
import com.superinter.proveedor.service.ProveedorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de las compras: entrada de mercancía y consultas (RF-14, RF-02, RF-25).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompraService {

    private static final String RECURSO = "Compra";

    private final CompraRepository compraRepository;
    private final ProveedorService proveedorService;
    private final ProductoService productoService;

    /**
     * Registra la entrada y suma el stock en la misma transacción: si una línea falla, no
     * queda guardada la compra ni el stock de las demás.
     *
     * @param idUsuario usuario autenticado, para el registro de actividades
     */
    @Transactional
    public CompraResponse registrar(int idUsuario, CompraRequest solicitud) {
        ProveedorResponse proveedor = proveedorService.obtenerPorId(solicitud.idProveedor());

        // Siempre en orden de idProducto: si dos operaciones simultáneas bloquearan los mismos
        // productos en distinto orden, cada una esperaría a la otra (interbloqueo).
        List<DetalleCompra> detalles = solicitud.lineas().stream()
                .sorted(Comparator.comparing(LineaCompraRequest::idProducto))
                .map(this::recibir)
                .toList();

        Compra compra = compraRepository.guardar(Compra.builder()
                .idProveedor(proveedor.idProveedor())
                .nombreProveedor(proveedor.nombre())
                .detalles(detalles)
                .build());

        // RNF-04. La tabla compras no guarda al usuario, así que el log es el único registro.
        log.info("Compra registrada: idCompra={}, idUsuario={}, idProveedor={}, total={}",
                compra.getIdCompra(), idUsuario, compra.getIdProveedor(), compra.calcularTotal());
        return CompraResponse.desde(compra);
    }

    private DetalleCompra recibir(LineaCompraRequest linea) {
        ProductoResponse producto = productoService.aumentarStock(linea.idProducto(), linea.cantidad());
        return DetalleCompra.builder()
                .idProducto(producto.idProducto())
                .codigoProducto(producto.codigo())
                .nombreProducto(producto.nombre())
                .cantidad(linea.cantidad())
                .precio(linea.precio())
                .build();
    }

    public CompraResponse obtenerPorId(int idCompra) {
        return compraRepository.buscarPorId(idCompra)
                .map(CompraResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException(RECURSO, idCompra));
    }

    public List<CompraResponse> buscar(LocalDate desde, LocalDate hasta, Integer idProveedor) {
        return compraRepository.buscar(desde, hasta, idProveedor).stream()
                .map(CompraResponse::desde)
                .toList();
    }
}

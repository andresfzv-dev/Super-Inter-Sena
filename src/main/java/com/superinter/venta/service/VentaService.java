package com.superinter.venta.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.superinter.common.exception.ConflictoException;
import com.superinter.common.exception.RecursoNoEncontradoException;
import com.superinter.producto.dto.ProductoResponse;
import com.superinter.producto.service.ProductoService;
import com.superinter.venta.domain.DetalleVenta;
import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.domain.Venta;
import com.superinter.venta.dto.LineaVentaRequest;
import com.superinter.venta.dto.VentaRequest;
import com.superinter.venta.dto.VentaResponse;
import com.superinter.venta.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de las ventas: registro, consulta y anulación (RF-07, RF-09, RF-10, RF-11).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VentaService {

    private static final String RECURSO = "Venta";

    private final VentaRepository ventaRepository;
    private final ProductoService productoService;

    /**
     * Registra la venta y descuenta el stock en la misma transacción: si una línea no tiene
     * stock, no queda guardada la venta ni el descuento de las demás (regla de negocio 2).
     *
     * @param idUsuario usuario autenticado, tomado del token
     */
    @Transactional
    public VentaResponse registrar(int idUsuario, VentaRequest solicitud) {
        // Siempre en orden de idProducto: si dos ventas simultáneas bloquearan los mismos
        // productos en distinto orden, cada una esperaría a la otra (interbloqueo).
        List<DetalleVenta> detalles = solicitud.lineas().stream()
                .sorted(Comparator.comparing(LineaVentaRequest::idProducto))
                .map(this::vender)
                .toList();

        int idVenta = ventaRepository.guardar(Venta.builder().idUsuario(idUsuario).detalles(detalles).build());
        Venta venta = buscarExistente(idVenta);

        // RNF-04: registro de actividades.
        log.info("Venta registrada: idVenta={}, idUsuario={}, total={}", idVenta, idUsuario, venta.calcularTotal());
        return VentaResponse.desde(venta);
    }

    /**
     * El precio se toma después de descontar el stock: la fila del producto ya está bloqueada
     * por esta transacción, así que nadie puede cambiarlo antes de guardar la venta.
     */
    private DetalleVenta vender(LineaVentaRequest linea) {
        ProductoResponse producto = productoService.descontarStock(linea.idProducto(), linea.cantidad());
        return DetalleVenta.builder()
                .idProducto(producto.idProducto())
                .codigoProducto(producto.codigo())
                .nombreProducto(producto.nombre())
                .cantidad(linea.cantidad())
                .precio(producto.precio())
                .build();
    }

    /**
     * Anula la venta y devuelve el stock en la misma transacción (RF-10).
     *
     * @param idUsuario usuario autenticado que anula, tomado del token
     * @throws RecursoNoEncontradoException si la venta no existe
     * @throws ConflictoException           si la venta ya estaba anulada
     */
    @Transactional
    public VentaResponse anular(int idVenta, int idUsuario, String motivo) {
        boolean anulada = ventaRepository.anular(idVenta, motivo, idUsuario);

        // Si no se actualizó ninguna fila hay dos causas posibles; si no existe, aquí sale el 404.
        Venta venta = buscarExistente(idVenta);
        if (!anulada) {
            throw new ConflictoException("La venta con id " + idVenta + " ya está anulada");
        }

        venta.getDetalles().stream()
                .sorted(Comparator.comparing(DetalleVenta::getIdProducto))
                .forEach(detalle -> productoService.aumentarStock(detalle.getIdProducto(), detalle.getCantidad()));

        // Se quitan los saltos de línea porque el motivo lo escribe el usuario y podría usarse
        // para agregar líneas falsas al log.
        log.info("Venta anulada: idVenta={}, idUsuario={}, motivo={}",
                idVenta, idUsuario, motivo.replaceAll("[\\r\\n]", " "));
        return VentaResponse.desde(venta);
    }

    public VentaResponse obtenerPorId(int idVenta) {
        return VentaResponse.desde(buscarExistente(idVenta));
    }

    public List<VentaResponse> buscar(LocalDate desde, LocalDate hasta, EstadoVenta estado) {
        return ventaRepository.buscar(desde, hasta, estado).stream()
                .map(VentaResponse::desde)
                .toList();
    }

    private Venta buscarExistente(int idVenta) {
        return ventaRepository.buscarPorId(idVenta)
                .orElseThrow(() -> new RecursoNoEncontradoException(RECURSO, idVenta));
    }
}

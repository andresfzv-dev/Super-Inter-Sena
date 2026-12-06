package com.superinter.venta.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import com.superinter.categoria.domain.Categoria;
import com.superinter.categoria.repository.CategoriaRepositoryEnMemoria;
import com.superinter.categoria.service.CategoriaService;
import com.superinter.common.exception.ConflictoException;
import com.superinter.common.exception.RecursoNoEncontradoException;
import com.superinter.producto.domain.Producto;
import com.superinter.producto.repository.ProductoRepositoryEnMemoria;
import com.superinter.producto.service.ProductoService;
import com.superinter.soporte.DatosDePrueba;
import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.dto.DetalleVentaResponse;
import com.superinter.venta.dto.LineaVentaRequest;
import com.superinter.venta.dto.VentaRequest;
import com.superinter.venta.dto.VentaResponse;
import com.superinter.venta.repository.VentaRepositoryEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Reglas de las ventas con repositorios en memoria. La reversión de la transacción necesita
 * una base de datos y se prueba en VentaApiIntegracionTest.
 */
class VentaServiceTest {

    private static final int ID_CAJERO = 1;
    private static final int ID_ADMINISTRADOR = 2;

    private ProductoRepositoryEnMemoria productos;
    private VentaRepositoryEnMemoria ventas;
    private VentaService ventaService;
    private int idArroz;
    private int idCafe;

    @BeforeEach
    void configurar() {
        Categoria categoria = Categoria.builder().idCategoria(1).nombre("Granos").build();
        productos = new ProductoRepositoryEnMemoria();
        ventas = new VentaRepositoryEnMemoria();
        ventaService = new VentaService(ventas,
                new ProductoService(productos, new CategoriaService(
                        new CategoriaRepositoryEnMemoria(List.of(categoria)))));

        idArroz = productos.guardar(DatosDePrueba.producto("ARROZ", "4500.50", 10, categoria)).getIdProducto();
        idCafe = productos.guardar(DatosDePrueba.producto("CAFE", "12500.00", 3, categoria)).getIdProducto();
    }

    @Test
    void registrarUsaElPrecioDelProductoCalculaTotalesYDescuentaElStock() {
        VentaResponse venta = vender(new LineaVentaRequest(idCafe, 1), new LineaVentaRequest(idArroz, 2));

        assertThat(venta.estado()).isEqualTo(EstadoVenta.REGISTRADA);
        assertThat(venta.idUsuario()).isEqualTo(ID_CAJERO);
        assertThat(venta.detalles()).extracting(DetalleVentaResponse::subtotal)
                .containsExactly(new BigDecimal("9001.00"), new BigDecimal("12500.00"));
        assertThat(venta.total()).isEqualByComparingTo("21501.00");
        assertThat(stockDe(idArroz)).isEqualTo(8);
        assertThat(stockDe(idCafe)).isEqualTo(2);
    }

    @Test
    void cambiarElPrecioDelProductoNoAlteraUnaVentaAnterior() {
        int idVenta = vender(new LineaVentaRequest(idArroz, 1)).idVenta();
        Producto arroz = productos.buscarPorId(idArroz).orElseThrow();

        productos.actualizar(arroz.toBuilder().precio(new BigDecimal("9999.00")).build());

        assertThat(ventaService.obtenerPorId(idVenta).total()).isEqualByComparingTo("4500.50");
    }

    @Test
    void registrarConStockInsuficienteLanzaConflictoYNoGuardaLaVenta() {
        assertThatThrownBy(() -> vender(new LineaVentaRequest(idCafe, 4)))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Stock insuficiente para el producto Producto CAFE");
        assertThat(ventas.buscar(null, null, null)).isEmpty();
        assertThat(stockDe(idCafe)).isEqualTo(3);
    }

    @Test
    void registrarConProductoInexistenteLanzaNoEncontrado() {
        assertThatThrownBy(() -> vender(new LineaVentaRequest(99, 1)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Producto con id 99 no existe");
    }

    @Test
    void anularGuardaLosDatosDeLaAnulacionYDevuelveElStock() {
        int idVenta = vender(new LineaVentaRequest(idArroz, 2), new LineaVentaRequest(idCafe, 3)).idVenta();

        VentaResponse anulada = ventaService.anular(idVenta, ID_ADMINISTRADOR, "Error de digitación");

        assertThat(anulada.estado()).isEqualTo(EstadoVenta.ANULADA);
        assertThat(anulada.motivoAnulacion()).isEqualTo("Error de digitación");
        assertThat(anulada.idUsuarioAnulacion()).isEqualTo(ID_ADMINISTRADOR);
        assertThat(anulada.fechaAnulacion()).isNotNull();
        assertThat(stockDe(idArroz)).isEqualTo(10);
        assertThat(stockDe(idCafe)).isEqualTo(3);
    }

    @Test
    void anularDosVecesLanzaConflictoYNoDevuelveElStockDeNuevo() {
        int idVenta = vender(new LineaVentaRequest(idArroz, 2)).idVenta();
        ventaService.anular(idVenta, ID_ADMINISTRADOR, "Primera");

        assertThatThrownBy(() -> ventaService.anular(idVenta, ID_ADMINISTRADOR, "Segunda"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La venta con id " + idVenta + " ya está anulada");
        assertThat(stockDe(idArroz)).isEqualTo(10);
    }

    @Test
    void anularUnaVentaInexistenteLanzaNoEncontrado() {
        assertThatThrownBy(() -> ventaService.anular(99, ID_ADMINISTRADOR, "Motivo"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    private VentaResponse vender(LineaVentaRequest... lineas) {
        return ventaService.registrar(ID_CAJERO, new VentaRequest(List.of(lineas)));
    }

    private int stockDe(int idProducto) {
        return productos.buscarPorId(idProducto).orElseThrow().getStock();
    }
}

package com.superinter.compra.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import com.superinter.categoria.domain.Categoria;
import com.superinter.categoria.repository.CategoriaRepositoryEnMemoria;
import com.superinter.categoria.service.CategoriaService;
import com.superinter.common.exception.RecursoNoEncontradoException;
import com.superinter.compra.dto.CompraRequest;
import com.superinter.compra.dto.CompraResponse;
import com.superinter.compra.dto.DetalleCompraResponse;
import com.superinter.compra.dto.LineaCompraRequest;
import com.superinter.compra.repository.CompraRepositoryEnMemoria;
import com.superinter.producto.repository.ProductoRepositoryEnMemoria;
import com.superinter.producto.service.ProductoService;
import com.superinter.proveedor.repository.ProveedorRepositoryEnMemoria;
import com.superinter.proveedor.service.ProveedorService;
import com.superinter.soporte.DatosDePrueba;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CompraServiceTest {

    private static final int ID_USUARIO = 1;

    private ProductoRepositoryEnMemoria productos;
    private CompraRepositoryEnMemoria compras;
    private CompraService compraService;
    private int idProveedor;
    private int idArroz;
    private int idCafe;

    @BeforeEach
    void configurar() {
        Categoria categoria = Categoria.builder().idCategoria(1).nombre("Granos").build();
        productos = new ProductoRepositoryEnMemoria();
        compras = new CompraRepositoryEnMemoria();
        ProveedorRepositoryEnMemoria proveedores = new ProveedorRepositoryEnMemoria();
        compraService = new CompraService(compras, new ProveedorService(proveedores),
                new ProductoService(productos, new CategoriaService(new CategoriaRepositoryEnMemoria(List.of(categoria)))));

        idProveedor = proveedores.guardar(DatosDePrueba.proveedor("Andina")).getIdProveedor();
        idArroz = productos.guardar(DatosDePrueba.producto("ARROZ", "4500.00", 5, categoria)).getIdProducto();
        idCafe = productos.guardar(DatosDePrueba.producto("CAFE", "12500.00", 0, categoria)).getIdProducto();
    }

    @Test
    void registrarSumaElStockYCalculaLosTotalesConElCosto() {
        CompraResponse compra = compraService.registrar(ID_USUARIO, solicitud(
                new LineaCompraRequest(idCafe, 3, new BigDecimal("9000.50")),
                new LineaCompraRequest(idArroz, 10, new BigDecimal("3200.00"))));

        assertThat(compra.total()).isEqualByComparingTo("59001.50");
        assertThat(compra.detalles()).extracting(DetalleCompraResponse::subtotal)
                .containsExactly(new BigDecimal("32000.00"), new BigDecimal("27001.50"));
        assertThat(stockDe(idArroz)).isEqualTo(15);
        assertThat(stockDe(idCafe)).isEqualTo(3);
    }

    @Test
    void registrarConProveedorInexistenteNoModificaElStock() {
        CompraRequest solicitud = new CompraRequest(99,
                List.of(new LineaCompraRequest(idArroz, 1, BigDecimal.ONE)));

        assertThatThrownBy(() -> compraService.registrar(ID_USUARIO, solicitud))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Proveedor con id 99 no existe");
        assertThat(stockDe(idArroz)).isEqualTo(5);
    }

    @Test
    void registrarConProductoInexistenteNoGuardaLaCompra() {
        assertThatThrownBy(() -> compraService.registrar(ID_USUARIO,
                solicitud(new LineaCompraRequest(99, 1, BigDecimal.ONE))))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Producto con id 99 no existe");
        assertThat(compras.buscar(null, null, null)).isEmpty();
    }

    @Test
    void obtenerUnaCompraInexistenteLanzaNoEncontrado() {
        assertThatThrownBy(() -> compraService.obtenerPorId(99))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Compra con id 99 no existe");
    }

    private CompraRequest solicitud(LineaCompraRequest... lineas) {
        return new CompraRequest(idProveedor, List.of(lineas));
    }

    private int stockDe(int idProducto) {
        return productos.buscarPorId(idProducto).orElseThrow().getStock();
    }
}

package com.superinter.compra.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import javax.sql.DataSource;

import com.superinter.categoria.repository.CategoriaRepository;
import com.superinter.compra.domain.Compra;
import com.superinter.compra.domain.DetalleCompra;
import com.superinter.producto.domain.Producto;
import com.superinter.producto.repository.ProductoRepository;
import com.superinter.proveedor.repository.ProveedorRepository;
import com.superinter.soporte.DatosDePrueba;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Prueba de integración de las compras contra la base de datos real.
 */
@SpringBootTest
class JdbcCompraRepositoryTest {

    private final CompraRepository compraRepository;
    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final CategoriaRepository categoriaRepository;
    private final DataSource dataSource;

    private Producto arroz;
    private Producto cafe;
    private int idProveedor;

    @Autowired
    JdbcCompraRepositoryTest(CompraRepository compraRepository,
                             ProductoRepository productoRepository,
                             ProveedorRepository proveedorRepository,
                             CategoriaRepository categoriaRepository,
                             DataSource dataSource) {
        this.compraRepository = compraRepository;
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.categoriaRepository = categoriaRepository;
        this.dataSource = dataSource;
    }

    @BeforeEach
    void preparar() throws SQLException {
        DatosDePrueba.eliminar(dataSource);
        var categoria = categoriaRepository.listarTodas().getFirst();
        arroz = productoRepository.guardar(DatosDePrueba.producto("ARROZ", "4500.00", 5, categoria));
        cafe = productoRepository.guardar(DatosDePrueba.producto("CAFE", "12500.00", 5, categoria));
        idProveedor = proveedorRepository.guardar(DatosDePrueba.proveedor("Andina")).getIdProveedor();
    }

    @AfterEach
    void limpiarDespues() throws SQLException {
        DatosDePrueba.eliminar(dataSource);
    }

    @Test
    void guardarInsertaLaCabeceraYElDetalle() {
        Compra guardada = compraRepository.guardar(compra(idProveedor));

        Compra consultada = compraRepository.buscarPorId(guardada.getIdCompra()).orElseThrow();
        assertThat(consultada.getFecha()).isEqualTo(LocalDate.now());
        assertThat(consultada.getNombreProveedor()).isEqualTo("TEST-Andina");
        assertThat(consultada.getDetalles()).extracting(DetalleCompra::getCodigoProducto)
                .containsExactly("TEST-ARROZ", "TEST-CAFE");
        assertThat(consultada.calcularTotal()).isEqualByComparingTo("41000.00");
    }

    @Test
    void buscarFiltraPorProveedorYPorRangoDeFechasIncluyendoLosLimites() {
        int idOtroProveedor = proveedorRepository.guardar(DatosDePrueba.proveedor("Otro")).getIdProveedor();
        int idPrimera = compraRepository.guardar(compra(idProveedor)).getIdCompra();
        int idSegunda = compraRepository.guardar(compra(idProveedor)).getIdCompra();
        compraRepository.guardar(compra(idOtroProveedor));
        LocalDate hoy = LocalDate.now();

        assertThat(compraRepository.buscar(hoy, hoy, idProveedor))
                .extracting(Compra::getIdCompra).containsExactly(idSegunda, idPrimera);
        assertThat(compraRepository.buscar(hoy.plusDays(1), null, idProveedor)).isEmpty();
        assertThat(compraRepository.buscar(null, hoy.minusDays(1), idProveedor)).isEmpty();
    }

    private Compra compra(int idProveedor) {
        return Compra.builder()
                .idProveedor(idProveedor)
                .detalles(List.of(detalle(arroz, 10, "3200.00"), detalle(cafe, 1, "9000.00")))
                .build();
    }

    private DetalleCompra detalle(Producto producto, int cantidad, String precio) {
        return DetalleCompra.builder()
                .idProducto(producto.getIdProducto())
                .cantidad(cantidad)
                .precio(new BigDecimal(precio))
                .build();
    }
}

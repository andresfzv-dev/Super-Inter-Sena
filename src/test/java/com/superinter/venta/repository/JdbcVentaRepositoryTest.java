package com.superinter.venta.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import javax.sql.DataSource;

import com.superinter.categoria.repository.CategoriaRepository;
import com.superinter.producto.repository.ProductoRepository;
import com.superinter.soporte.DatosDePrueba;
import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.repository.UsuarioRepository;
import com.superinter.venta.domain.DetalleVenta;
import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.domain.Venta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Prueba de integración de las ventas contra la base de datos real. Los filtros se verifican
 * por contenido y no por cantidad, porque la tabla puede tener ventas que no son de prueba.
 */
@SpringBootTest
class JdbcVentaRepositoryTest {

    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final DataSource dataSource;

    private int idProducto;
    private int idUsuario;

    @Autowired
    JdbcVentaRepositoryTest(VentaRepository ventaRepository,
                            ProductoRepository productoRepository,
                            UsuarioRepository usuarioRepository,
                            CategoriaRepository categoriaRepository,
                            DataSource dataSource) {
        this.ventaRepository = ventaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.dataSource = dataSource;
    }

    @BeforeEach
    void preparar() throws SQLException {
        DatosDePrueba.eliminar(dataSource);
        idProducto = productoRepository.guardar(DatosDePrueba.producto("ARROZ", "4500.00", 5,
                categoriaRepository.listarTodas().getFirst())).getIdProducto();
        idUsuario = usuarioRepository.guardar(DatosDePrueba.usuario(Rol.CAJERO)).getIdUsuario();
    }

    @AfterEach
    void limpiarDespues() throws SQLException {
        DatosDePrueba.eliminar(dataSource);
    }

    @Test
    void guardarInsertaLaCabeceraYElDetalle() {
        Venta venta = ventaRepository.buscarPorId(guardarVenta()).orElseThrow();

        assertThat(venta.getFecha()).isEqualTo(LocalDate.now());
        assertThat(venta.getEstado()).isEqualTo(EstadoVenta.REGISTRADA);
        assertThat(venta.getNombreUsuario()).isEqualTo("Prueba Cajero");
        assertThat(venta.getDetalles()).singleElement()
                .satisfies(detalle -> assertThat(detalle.getCodigoProducto()).isEqualTo("TEST-ARROZ"));
        assertThat(venta.calcularTotal()).isEqualByComparingTo("9000.00");
        assertThat(venta.getFechaAnulacion()).isNull();
        assertThat(venta.getIdUsuarioAnulacion()).isNull();
    }

    @Test
    void anularSoloActualizaUnaVentaRegistrada() {
        int idVenta = guardarVenta();

        assertThat(ventaRepository.anular(idVenta, "Error", idUsuario)).isTrue();
        assertThat(ventaRepository.anular(idVenta, "Otra vez", idUsuario)).isFalse();

        Venta anulada = ventaRepository.buscarPorId(idVenta).orElseThrow();
        assertThat(anulada.getEstado()).isEqualTo(EstadoVenta.ANULADA);
        assertThat(anulada.getMotivoAnulacion()).isEqualTo("Error");
        assertThat(anulada.getIdUsuarioAnulacion()).isEqualTo(idUsuario);
        assertThat(anulada.getFechaAnulacion()).isNotNull();
    }

    @Test
    void buscarFiltraPorFechasYEstado() {
        int idRegistrada = guardarVenta();
        int idAnulada = guardarVenta();
        ventaRepository.anular(idAnulada, "Error", idUsuario);
        LocalDate hoy = LocalDate.now();

        assertThat(ids(hoy, hoy, null)).contains(idRegistrada, idAnulada);
        assertThat(ids(hoy, hoy, EstadoVenta.REGISTRADA)).contains(idRegistrada).doesNotContain(idAnulada);
        assertThat(ids(null, null, EstadoVenta.ANULADA)).contains(idAnulada).doesNotContain(idRegistrada);
        assertThat(ids(hoy.plusDays(1), null, null)).doesNotContain(idRegistrada, idAnulada);
        assertThat(ids(null, hoy.minusDays(1), null)).doesNotContain(idRegistrada, idAnulada);
    }

    private List<Integer> ids(LocalDate desde, LocalDate hasta, EstadoVenta estado) {
        return ventaRepository.buscar(desde, hasta, estado).stream().map(Venta::getIdVenta).toList();
    }

    private int guardarVenta() {
        return ventaRepository.guardar(Venta.builder()
                .idUsuario(idUsuario)
                .detalles(List.of(DetalleVenta.builder()
                        .idProducto(idProducto)
                        .cantidad(2)
                        .precio(new BigDecimal("4500.00"))
                        .build()))
                .build());
    }
}

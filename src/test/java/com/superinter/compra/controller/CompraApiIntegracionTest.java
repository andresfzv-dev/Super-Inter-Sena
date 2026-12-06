package com.superinter.compra.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;

import com.superinter.categoria.repository.CategoriaRepository;
import com.superinter.producto.repository.ProductoRepository;
import com.superinter.proveedor.repository.ProveedorRepository;
import com.superinter.soporte.DatosDePrueba;
import com.superinter.soporte.PruebaApi;
import com.superinter.usuario.domain.Rol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/**
 * Prueba de punta a punta de las compras. Los permisos por rol están en MatrizDeRolesTest.
 */
class CompraApiIntegracionTest extends PruebaApi {

    private static final String RUTA = "/api/compras";

    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final CategoriaRepository categoriaRepository;

    private String token;
    private int idProducto;
    private int idProveedor;

    @Autowired
    CompraApiIntegracionTest(ProductoRepository productoRepository,
                             ProveedorRepository proveedorRepository,
                             CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @BeforeEach
    void preparar() {
        token = tokenDe(Rol.COMPRAS);
        idProducto = productoRepository.guardar(DatosDePrueba.producto("ARROZ", "4500.00", 5,
                categoriaRepository.listarTodas().getFirst())).getIdProducto();
        idProveedor = proveedorRepository.guardar(DatosDePrueba.proveedor("Andina")).getIdProveedor();
    }

    @Test
    void registrarResponde201ConLocationYSumaElStock() throws Exception {
        HttpResponse<String> respuesta = post(RUTA, compra(linea(idProducto, 10)), token);

        assertThat(respuesta.statusCode()).isEqualTo(201);
        JsonNode cuerpo = json(respuesta);
        String ruta = RUTA + "/" + cuerpo.get("idCompra").asInt();
        assertThat(respuesta.headers().firstValue("Location"))
                .hasValueSatisfying(ubicacion -> assertThat(ubicacion).endsWith(ruta));
        assertThat(cuerpo.get("total").decimalValue()).isEqualByComparingTo("32000.00");
        assertThat(stock()).isEqualTo(15);

        assertThat(json(get(ruta, token)).get("detalles").size()).isEqualTo(1);
        assertThat(json(get(RUTA + "?idProveedor=" + idProveedor, token)).size()).isEqualTo(1);
    }

    @Test
    void siLaSegundaLineaFallaNoQuedaLaCompraNiElStockDeLaPrimera() throws Exception {
        HttpResponse<String> respuesta =
                post(RUTA, compra(linea(idProducto, 10) + "," + linea(ID_INEXISTENTE, 1)), token);

        assertThat(respuesta.statusCode()).isEqualTo(404);
        assertThat(stock()).isEqualTo(5);
        assertThat(json(get(RUTA + "?idProveedor=" + idProveedor, token)).isEmpty()).isTrue();
    }

    @Test
    void unaLineaInvalidaResponde400IndicandoSuPosicion() throws Exception {
        HttpResponse<String> respuesta = post(RUTA, compra(linea(idProducto, 0)), token);

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json(respuesta).get("errores").propertyNames()).containsExactly("lineas[0].cantidad");
    }

    @Test
    void unaFechaConOtroFormatoResponde400() throws Exception {
        HttpResponse<String> respuesta = get(RUTA + "?desde=06-12-2026", token);

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json(respuesta).get("detail").asString())
                .isEqualTo("El parámetro desde tiene un formato inválido");
    }

    @Test
    void elProductoYElProveedorConComprasNoSePuedenEliminar() throws Exception {
        post(RUTA, compra(linea(idProducto, 1)), token);
        String administrador = tokenDe(Rol.ADMINISTRADOR);

        assertThat(enviar("DELETE", "/api/productos/" + idProducto, null, administrador).statusCode()).isEqualTo(409);
        assertThat(enviar("DELETE", "/api/proveedores/" + idProveedor, null, administrador).statusCode())
                .isEqualTo(409);
    }

    private String compra(String lineas) {
        return "{\"idProveedor\": %d, \"lineas\": [%s]}".formatted(idProveedor, lineas);
    }

    private String linea(int idProducto, int cantidad) {
        return "{\"idProducto\": %d, \"cantidad\": %d, \"precio\": 3200.00}".formatted(idProducto, cantidad);
    }

    private int stock() {
        return productoRepository.buscarPorId(idProducto).orElseThrow().getStock();
    }
}

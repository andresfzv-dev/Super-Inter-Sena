package com.superinter.venta.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.superinter.categoria.repository.CategoriaRepository;
import com.superinter.producto.repository.ProductoRepository;
import com.superinter.soporte.DatosDePrueba;
import com.superinter.soporte.PruebaApi;
import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/**
 * Prueba de punta a punta de las ventas: transacción, control de stock y anulación.
 * Los permisos por rol están en MatrizDeRolesTest.
 */
class VentaApiIntegracionTest extends PruebaApi {

    private static final String RUTA = "/api/ventas";

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    private Usuario cajero;
    private String token;
    private int idArroz;
    private int idCafe;

    @Autowired
    VentaApiIntegracionTest(ProductoRepository productoRepository, CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @BeforeEach
    void preparar() {
        cajero = crearUsuario(Rol.CAJERO);
        token = tokenDe(cajero);
        // El arroz se guarda primero para que tenga el id menor y se procese antes que el café.
        idArroz = guardarProducto("ARROZ", "4500.00", 10);
        idCafe = guardarProducto("CAFE", "12500.00", 5);
    }

    @Test
    void registrarResponde201ConElUsuarioDelTokenYElPrecioDelProducto() throws Exception {
        // El usuario y el precio que envía el cliente no deben tener efecto.
        HttpResponse<String> respuesta = post(RUTA, """
                {"idUsuario": 1, "lineas": [{"idProducto": %d, "cantidad": 2, "precio": 1}]}
                """.formatted(idArroz), token);

        assertThat(respuesta.statusCode()).isEqualTo(201);
        JsonNode venta = json(respuesta);
        String ruta = RUTA + "/" + venta.get("idVenta").asInt();
        assertThat(respuesta.headers().firstValue("Location"))
                .hasValueSatisfying(ubicacion -> assertThat(ubicacion).endsWith(ruta));
        assertThat(venta.get("idUsuario").asInt()).isEqualTo(cajero.getIdUsuario());
        assertThat(venta.get("total").decimalValue()).isEqualByComparingTo("9000.00");
        assertThat(stockDe(idArroz)).isEqualTo(8);
        assertThat(json(get(ruta, token)).get("estado").asString()).isEqualTo("REGISTRADA");
    }

    @Test
    void siLaSegundaLineaNoTieneStockNoQuedaLaVentaNiElDescuentoDeLaPrimera() throws Exception {
        HttpResponse<String> respuesta = post(RUTA, venta(linea(idArroz, 2), linea(idCafe, 6)), token);

        assertThat(respuesta.statusCode()).isEqualTo(409);
        assertThat(json(respuesta).get("detail").asString())
                .isEqualTo("Stock insuficiente para el producto Producto CAFE");
        assertThat(stockDe(idArroz)).isEqualTo(10);
        assertThat(stockDe(idCafe)).isEqualTo(5);
        assertThat(ventasDelCajero()).isZero();
    }

    @Test
    void siFallaElGuardadoDeLaVentaSeRevierteElStockYaDescontado() throws Exception {
        // Token válido de un usuario que no está en la base de datos: el stock se descuenta y
        // después la llave foránea rechaza la venta.
        String tokenSinUsuario = tokenDe(cajero.toBuilder().idUsuario(ID_INEXISTENTE).build());

        assertThat(post(RUTA, venta(linea(idArroz, 2)), tokenSinUsuario).statusCode()).isEqualTo(409);
        assertThat(stockDe(idArroz)).isEqualTo(10);
    }

    @Test
    void lasVentasSimultaneasNuncaVendenMasDelStockNiSeBloquean() throws Exception {
        // 20 ventas de los dos productos, la mitad en orden inverso, y solo 5 unidades de café.
        List<Callable<Integer>> peticiones = new ArrayList<>();
        for (int numero = 0; numero < 20; numero++) {
            List<String> lineas = new ArrayList<>(List.of(linea(idArroz, 1), linea(idCafe, 1)));
            if (numero % 2 == 0) {
                Collections.reverse(lineas);
            }
            peticiones.add(() -> post(RUTA, venta(lineas.toArray(String[]::new)), token).statusCode());
        }

        List<Integer> estados = new ArrayList<>();
        try (ExecutorService ejecutor = Executors.newFixedThreadPool(20)) {
            for (Future<Integer> resultado : ejecutor.invokeAll(peticiones)) {
                estados.add(resultado.get());
            }
        }

        assertThat(estados).containsOnly(201, 409);
        assertThat(Collections.frequency(estados, 201)).isEqualTo(5);
        assertThat(stockDe(idCafe)).isZero();
        assertThat(stockDe(idArroz)).isEqualTo(5);
    }

    @Test
    void anularDevuelveElStockYUnaSegundaAnulacionResponde409() throws Exception {
        int idVenta = json(post(RUTA, venta(linea(idArroz, 3)), token)).get("idVenta").asInt();
        Usuario administrador = crearUsuario(Rol.ADMINISTRADOR);
        String ruta = RUTA + "/" + idVenta + "/anulacion";
        String motivo = "{\"motivo\": \"Error en la cantidad\"}";

        HttpResponse<String> respuesta = post(ruta, motivo, tokenDe(administrador));

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(json(respuesta).get("estado").asString()).isEqualTo("ANULADA");
        assertThat(json(respuesta).get("motivoAnulacion").asString()).isEqualTo("Error en la cantidad");
        assertThat(json(respuesta).get("idUsuarioAnulacion").asInt()).isEqualTo(administrador.getIdUsuario());
        assertThat(stockDe(idArroz)).isEqualTo(10);

        assertThat(post(ruta, motivo, tokenDe(administrador)).statusCode()).isEqualTo(409);
        assertThat(stockDe(idArroz)).isEqualTo(10);
    }

    @Test
    void unaVentaInvalidaResponde400ConElErrorDelCampo() throws Exception {
        assertThat(json(post(RUTA, venta(), token)).get("errores").propertyNames()).containsExactly("lineas");

        HttpResponse<String> repetido = post(RUTA, venta(linea(idArroz, 1), linea(idArroz, 1)), token);
        assertThat(repetido.statusCode()).isEqualTo(400);
        assertThat(json(repetido).get("errores").get("lineas").asString())
                .isEqualTo("Un producto no puede aparecer en más de una línea");
    }

    @Test
    void unEstadoDesconocidoEnElFiltroResponde400() throws Exception {
        assertThat(get(RUTA + "?estado=PAGADA", token).statusCode()).isEqualTo(400);
    }

    private long ventasDelCajero() throws Exception {
        long cantidad = 0;
        for (JsonNode venta : json(get(RUTA, token))) {
            if (venta.get("idUsuario").asInt() == cajero.getIdUsuario()) {
                cantidad++;
            }
        }
        return cantidad;
    }

    private String venta(String... lineas) {
        return "{\"lineas\": [" + String.join(",", lineas) + "]}";
    }

    private String linea(int idProducto, int cantidad) {
        return "{\"idProducto\": %d, \"cantidad\": %d}".formatted(idProducto, cantidad);
    }

    private int guardarProducto(String codigo, String precio, int stock) {
        return productoRepository.guardar(DatosDePrueba.producto(codigo, precio, stock,
                categoriaRepository.listarTodas().getFirst())).getIdProducto();
    }

    private int stockDe(int idProducto) {
        return productoRepository.buscarPorId(idProducto).orElseThrow().getStock();
    }
}

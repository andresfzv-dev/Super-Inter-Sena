package com.superinter.reporte;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.superinter.categoria.repository.CategoriaRepository;
import com.superinter.soporte.PruebaApi;
import com.superinter.usuario.domain.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/**
 * Flujo completo del inventario, en el que cada rol hace su parte por la API, y pruebas de los
 * reportes.
 *
 * <p>La base de datos puede tener ventas y productos reales, así que el reporte del día se
 * compara antes y después, y los listados se verifican por contenido.
 */
class FlujoInventarioIntegracionTest extends PruebaApi {

    private static final String CORREO_CAJERO = "test-flujo@ejemplo.com";
    private static final String CONTRASENA = "Clave-Segura-2026";

    private final CategoriaRepository categoriaRepository;

    @Autowired
    FlujoInventarioIntegracionTest(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Test
    void compraVentaReporteAnulacionEHistorial() throws Exception {
        String auxiliar = tokenDe(Rol.AUXILIAR_INVENTARIOS);
        String compras = tokenDe(Rol.COMPRAS);
        String gerente = tokenDe(Rol.GERENTE);
        String administrador = tokenDe(Rol.ADMINISTRADOR);
        String cajero = registrarEIniciarSesion();

        int idProducto = crearProducto(auxiliar, "FLUJO", 0, null);
        int idProveedor = json(post("/api/proveedores", "{\"nombre\": \"TEST-Flujo\"}", compras))
                .get("idProveedor").asInt();
        JsonNode reporteInicial = json(get("/api/reportes/ventas-diarias", gerente));

        // 1. La compra sube el stock.
        HttpResponse<String> compra = post("/api/compras", """
                {"idProveedor": %d, "lineas": [{"idProducto": %d, "cantidad": 10, "precio": 3000}]}
                """.formatted(idProveedor, idProducto), compras);
        assertThat(compra.statusCode()).isEqualTo(201);
        assertThat(stockDe(idProducto, cajero)).isEqualTo(10);

        // 2. La venta lo baja.
        HttpResponse<String> venta = post("/api/ventas", venta(idProducto, 4), cajero);
        assertThat(venta.statusCode()).isEqualTo(201);
        int idVenta = json(venta).get("idVenta").asInt();
        assertThat(stockDe(idProducto, cajero)).isEqualTo(6);

        // 3. Una venta mayor al stock se rechaza.
        assertThat(post("/api/ventas", venta(idProducto, 7), cajero).statusCode()).isEqualTo(409);
        assertThat(stockDe(idProducto, cajero)).isEqualTo(6);

        // 4. El reporte del día incluye la venta.
        JsonNode reporte = json(get("/api/reportes/ventas-diarias", gerente));
        assertThat(reporte.get("fecha").asString()).isEqualTo(LocalDate.now().toString());
        assertThat(diferencia(reporte, reporteInicial, "ventasRegistradas")).isEqualByComparingTo("1");
        assertThat(diferencia(reporte, reporteInicial, "totalVendido")).isEqualByComparingTo("18000.00");

        // 5. La anulación devuelve el stock y descuenta la venta del total.
        assertThat(post("/api/ventas/" + idVenta + "/anulacion", "{\"motivo\": \"Prueba\"}", administrador)
                .statusCode()).isEqualTo(200);
        assertThat(stockDe(idProducto, cajero)).isEqualTo(10);
        JsonNode reporteFinal = json(get("/api/reportes/ventas-diarias", gerente));
        assertThat(diferencia(reporteFinal, reporteInicial, "ventasRegistradas")).isEqualByComparingTo("0");
        assertThat(diferencia(reporteFinal, reporteInicial, "ventasAnuladas")).isEqualByComparingTo("1");
        assertThat(diferencia(reporteFinal, reporteInicial, "totalVendido")).isEqualByComparingTo("0");

        // 6. El historial muestra los tres movimientos en orden.
        JsonNode historial = json(get("/api/productos/" + idProducto + "/historial", auxiliar));
        assertThat(valores(historial, "tipo")).containsExactly("COMPRA", "VENTA", "ANULACION");
        assertThat(valores(historial, "cantidad")).containsExactly("10", "4", "4");
        assertThat(historial.get(0).get("referencia").asInt())
                .isEqualTo(json(compra).get("idCompra").asInt());
        assertThat(historial.get(1).get("referencia").asInt()).isEqualTo(idVenta);
        assertThat(historial.get(2).get("referencia").asInt()).isEqualTo(idVenta);
    }

    @Test
    void elHistorialDistingueUnProductoSinMovimientosDeUnoInexistente() throws Exception {
        String auxiliar = tokenDe(Rol.AUXILIAR_INVENTARIOS);
        int idProducto = crearProducto(auxiliar, "NUEVO", 1, null);

        assertThat(json(get("/api/productos/" + idProducto + "/historial", auxiliar)).isEmpty()).isTrue();
        assertThat(get("/api/productos/" + ID_INEXISTENTE + "/historial", auxiliar).statusCode()).isEqualTo(404);
    }

    @Test
    void ventasDiariasDeUnDiaSinVentasDevuelveCeros() throws Exception {
        JsonNode reporte = json(get("/api/reportes/ventas-diarias?fecha=1999-01-01", tokenDe(Rol.GERENTE)));

        assertThat(reporte.get("ventasRegistradas").asInt()).isZero();
        assertThat(reporte.get("ventasAnuladas").asInt()).isZero();
        assertThat(reporte.get("totalVendido").decimalValue()).isZero();
    }

    @Test
    void stockBajoUsaElUmbral5EIncluyeLosAgotados() throws Exception {
        String token = tokenDe(Rol.AUXILIAR_INVENTARIOS);
        crearProducto(token, "S0", 0, null);
        crearProducto(token, "S5", 5, null);
        crearProducto(token, "S6", 6, null);

        assertThat(valores(json(get("/api/reportes/stock-bajo", token)), "codigo"))
                .containsSubsequence("TEST-S0", "TEST-S5").doesNotContain("TEST-S6");
        assertThat(valores(json(get("/api/reportes/stock-bajo?umbral=6", token)), "codigo")).contains("TEST-S6");
        assertThat(valores(json(get("/api/reportes/stock-bajo?umbral=0", token)), "codigo"))
                .contains("TEST-S0").doesNotContain("TEST-S5");
    }

    @Test
    void proximosAVencerIncluyeDesdeHoyHastaElLimiteYNoLosVencidos() throws Exception {
        String token = tokenDe(Rol.AUXILIAR_INVENTARIOS);
        LocalDate hoy = LocalDate.now();
        crearProducto(token, "AYER", 1, hoy.minusDays(1));
        crearProducto(token, "HOY", 1, hoy);
        crearProducto(token, "D30", 1, hoy.plusDays(30));
        crearProducto(token, "D31", 1, hoy.plusDays(31));
        crearProducto(token, "SINFECHA", 1, null);

        assertThat(valores(json(get("/api/reportes/proximos-a-vencer", token)), "codigo"))
                .containsSubsequence("TEST-HOY", "TEST-D30")
                .doesNotContain("TEST-AYER", "TEST-D31", "TEST-SINFECHA");
        assertThat(valores(json(get("/api/reportes/proximos-a-vencer?dias=31", token)), "codigo"))
                .contains("TEST-D31");
    }

    @Test
    void losParametrosFueraDeRangoResponden400ConElMotivo() throws Exception {
        String token = tokenDe(Rol.GERENTE);

        HttpResponse<String> umbral = get("/api/reportes/stock-bajo?umbral=-1", token);
        assertThat(umbral.statusCode()).isEqualTo(400);
        assertThat(json(umbral).get("detail").asString()).isEqualTo("El umbral no puede ser negativo");
        assertThat(get("/api/reportes/proximos-a-vencer?dias=3651", token).statusCode()).isEqualTo(400);
        assertThat(get("/api/reportes/ventas-diarias?fecha=hoy", token).statusCode()).isEqualTo(400);
    }

    /** El cajero usa el registro y el inicio de sesión reales, no un token emitido por la prueba. */
    private String registrarEIniciarSesion() throws Exception {
        post("/api/auth/registro", """
                {"nombre": "Cajero de prueba", "correo": "%s", "contrasena": "%s"}
                """.formatted(CORREO_CAJERO, CONTRASENA), null);
        return json(post("/api/auth/login", """
                {"correo": "%s", "contrasena": "%s"}
                """.formatted(CORREO_CAJERO, CONTRASENA), null)).get("token").asString();
    }

    private int crearProducto(String token, String sufijo, int stock, LocalDate vencimiento) throws Exception {
        HttpResponse<String> respuesta = post("/api/productos", """
                {"codigo": "TEST-%s", "nombre": "Producto %s", "precio": 4500, "stock": %d,
                 "fechaVencimiento": %s, "idCategoria": %d}
                """.formatted(sufijo, sufijo, stock, vencimiento == null ? null : "\"" + vencimiento + "\"",
                categoriaRepository.listarTodas().getFirst().getIdCategoria()), token);
        assertThat(respuesta.statusCode()).isEqualTo(201);
        return json(respuesta).get("idProducto").asInt();
    }

    private String venta(int idProducto, int cantidad) {
        return "{\"lineas\": [{\"idProducto\": %d, \"cantidad\": %d}]}".formatted(idProducto, cantidad);
    }

    private int stockDe(int idProducto, String token) throws Exception {
        return json(get("/api/productos/" + idProducto, token)).get("stock").asInt();
    }

    private BigDecimal diferencia(JsonNode despues, JsonNode antes, String campo) {
        return despues.get(campo).decimalValue().subtract(antes.get(campo).decimalValue());
    }

    private List<String> valores(JsonNode lista, String campo) {
        List<String> valores = new ArrayList<>();
        lista.forEach(elemento -> valores.add(elemento.get(campo).asString()));
        return valores;
    }
}

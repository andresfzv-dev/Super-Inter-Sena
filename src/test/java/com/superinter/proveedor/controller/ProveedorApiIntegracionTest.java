package com.superinter.proveedor.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;

import com.superinter.soporte.PruebaApi;
import com.superinter.usuario.domain.Rol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Prueba de punta a punta de la API de proveedores con el rol COMPRAS.
 * Los permisos de los demás roles se verifican en MatrizDeRolesTest.
 */
class ProveedorApiIntegracionTest extends PruebaApi {

    private static final String RUTA = "/api/proveedores";
    private static final String PROVEEDOR = """
            {"nombre": "TEST-Andina", "contacto": "María Peña", "telefono": "604 555 0101", "correo": ""}
            """;

    private String token;

    @BeforeEach
    void autenticar() {
        token = tokenDe(Rol.COMPRAS);
    }

    @Test
    void registrarResponde201ConLocationYElProveedorPuedeConsultarse() throws Exception {
        HttpResponse<String> respuesta = post(RUTA, PROVEEDOR, token);

        assertThat(respuesta.statusCode()).isEqualTo(201);
        int id = json(respuesta).get("idProveedor").asInt();
        assertThat(respuesta.headers().firstValue("Location"))
                .hasValueSatisfying(ruta -> assertThat(ruta).endsWith(RUTA + "/" + id));

        HttpResponse<String> consulta = get(RUTA + "/" + id, token);
        assertThat(consulta.statusCode()).isEqualTo(200);
        assertThat(json(consulta).get("contacto").asString()).isEqualTo("María Peña");
        assertThat(json(consulta).get("correo").isNull()).isTrue();
    }

    @Test
    void buscarFiltraPorNombreSinDistinguirMayusculas() throws Exception {
        post(RUTA, PROVEEDOR, token);

        assertThat(json(get(RUTA + "?nombre=test-ANDINA", token)).size()).isEqualTo(1);
        assertThat(json(get(RUTA + "?nombre=TEST-no-existe", token)).isEmpty()).isTrue();
    }

    @Test
    void actualizarReemplazaLosDatosYEliminarBorraElProveedor() throws Exception {
        String ruta = RUTA + "/" + json(post(RUTA, PROVEEDOR, token)).get("idProveedor").asInt();

        HttpResponse<String> actualizado = enviar("PUT", ruta, "{\"nombre\": \"TEST-Andina SAS\"}", token);
        assertThat(actualizado.statusCode()).isEqualTo(200);
        assertThat(json(actualizado).get("nombre").asString()).isEqualTo("TEST-Andina SAS");
        assertThat(json(actualizado).get("contacto").isNull()).isTrue();

        assertThat(enviar("DELETE", ruta, null, token).statusCode()).isEqualTo(204);
        assertThat(get(ruta, token).statusCode()).isEqualTo(404);
    }

    @Test
    void datosInvalidosResponde400ConLosErroresPorCampo() throws Exception {
        HttpResponse<String> respuesta = post(RUTA, "{\"nombre\": \" \", \"telefono\": \"abc\"}", token);

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json(respuesta).get("errores").propertyNames())
                .containsExactlyInAnyOrder("nombre", "telefono");
    }

    @Test
    void nombreRepetidoResponde409() throws Exception {
        post(RUTA, PROVEEDOR, token);

        assertThat(post(RUTA, PROVEEDOR, token).statusCode()).isEqualTo(409);
    }
}

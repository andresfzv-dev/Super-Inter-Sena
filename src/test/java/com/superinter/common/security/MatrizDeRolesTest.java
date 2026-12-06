package com.superinter.common.security;

import static com.superinter.usuario.domain.Rol.ADMINISTRADOR;
import static com.superinter.usuario.domain.Rol.AUXILIAR_INVENTARIOS;
import static com.superinter.usuario.domain.Rol.CAJERO;
import static com.superinter.usuario.domain.Rol.COMPRAS;
import static com.superinter.usuario.domain.Rol.GERENTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.net.http.HttpResponse;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

import com.superinter.soporte.DatosDePrueba;
import com.superinter.soporte.PruebaApi;
import com.superinter.usuario.domain.Rol;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Compara la matriz de permisos de SeguridadConfig con la definida para la evidencia:
 * cada operación se prueba con los cinco roles y sin token.
 *
 * <p>Las peticiones de escritura usan cuerpos vacíos o ids inexistentes: un rol autorizado
 * recibe 400 o 404 y nunca modifica datos. Lo que se verifica es si responde 403 o no.
 */
class MatrizDeRolesTest extends PruebaApi {

    private static final Set<Rol> TODOS = EnumSet.allOf(Rol.class);

    static Stream<Arguments> operaciones() {
        return Stream.of(
                arguments("GET", "/api/auth/perfil", TODOS),
                arguments("GET", "/api/productos", TODOS),
                arguments("GET", "/api/productos/999999", TODOS),
                arguments("GET", "/api/categorias", TODOS),
                arguments("POST", "/api/productos", Set.of(ADMINISTRADOR, AUXILIAR_INVENTARIOS)),
                arguments("PUT", "/api/productos/999999", Set.of(ADMINISTRADOR, AUXILIAR_INVENTARIOS)),
                arguments("DELETE", "/api/productos/999999", Set.of(ADMINISTRADOR, AUXILIAR_INVENTARIOS)),
                arguments("GET", "/api/productos/999999/historial",
                        Set.of(ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS)),
                arguments("GET", "/api/proveedores", Set.of(ADMINISTRADOR, GERENTE, COMPRAS)),
                arguments("GET", "/api/proveedores/999999", Set.of(ADMINISTRADOR, GERENTE, COMPRAS)),
                arguments("POST", "/api/proveedores", Set.of(ADMINISTRADOR, COMPRAS)),
                arguments("PUT", "/api/proveedores/999999", Set.of(ADMINISTRADOR, COMPRAS)),
                arguments("DELETE", "/api/proveedores/999999", Set.of(ADMINISTRADOR, COMPRAS)),
                arguments("POST", "/api/compras", Set.of(ADMINISTRADOR, AUXILIAR_INVENTARIOS, COMPRAS)),
                arguments("GET", "/api/compras", Set.of(ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS, COMPRAS)),
                arguments("GET", "/api/compras/999999",
                        Set.of(ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS, COMPRAS)),
                arguments("POST", "/api/ventas", Set.of(ADMINISTRADOR, CAJERO)),
                arguments("GET", "/api/ventas", Set.of(ADMINISTRADOR, GERENTE, CAJERO)),
                arguments("GET", "/api/ventas/999999", Set.of(ADMINISTRADOR, GERENTE, CAJERO)),
                arguments("POST", "/api/ventas/999999/anulacion", Set.of(ADMINISTRADOR)),
                arguments("GET", "/api/reportes/ventas-diarias", Set.of(ADMINISTRADOR, GERENTE)),
                arguments("GET", "/api/reportes/stock-bajo",
                        Set.of(ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS)),
                arguments("GET", "/api/reportes/proximos-a-vencer",
                        Set.of(ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS)),
                arguments("GET", "/api/usuarios", Set.of(ADMINISTRADOR)),
                arguments("GET", "/api/usuarios/999999", Set.of(ADMINISTRADOR)),
                arguments("PATCH", "/api/usuarios/999999/rol", Set.of(ADMINISTRADOR)),
                // Rutas y métodos fuera de la matriz: denegados para todos.
                arguments("GET", "/api/ruta-sin-regla", Set.of()),
                arguments("DELETE", "/api/ventas/999999", Set.of()),
                arguments("DELETE", "/api/compras/999999", Set.of()));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operaciones")
    void cadaOperacionSoloAdmiteLosRolesDeLaMatriz(String metodo, String ruta, Set<Rol> autorizados)
            throws Exception {
        String cuerpo = metodo.startsWith("P") ? "{}" : null;
        SoftAssertions verificaciones = new SoftAssertions();

        verificaciones.assertThat(enviar(metodo, ruta, cuerpo, null).statusCode())
                .as("sin token").isEqualTo(401);

        for (Rol rol : Rol.values()) {
            // El usuario no se guarda: los permisos dependen solo del rol del token.
            String token = tokenDe(DatosDePrueba.usuario(rol).toBuilder().idUsuario(ID_INEXISTENTE).build());
            int estado = enviar(metodo, ruta, cuerpo, token).statusCode();

            if (autorizados.contains(rol)) {
                verificaciones.assertThat(estado).as("%s autorizado", rol).isNotIn(401, 403, 500);
            } else {
                verificaciones.assertThat(estado).as("%s sin permiso", rol).isEqualTo(403);
            }
        }
        verificaciones.assertAll();
    }

    @Test
    void elRechazoPorRolSeRespondeEnProblemDetailYEnEspanol() throws Exception {
        HttpResponse<String> respuesta = get("/api/usuarios", tokenDe(CAJERO));

        assertThat(respuesta.statusCode()).isEqualTo(403);
        assertThat(json(respuesta).get("title").asString()).isEqualTo("Acceso denegado");
        assertThat(json(respuesta).get("detail").asString())
                .isEqualTo("Su rol no tiene permiso para realizar esta operación");
    }

    @Test
    void unJsonMalFormadoResponde400EnEspanol() throws Exception {
        HttpResponse<String> respuesta = post("/api/productos", "{", tokenDe(ADMINISTRADOR));

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json(respuesta).get("detail").asString()).contains("no es un JSON válido");
    }

    @Test
    void unIdQueNoEsNumeroResponde400EnEspanol() throws Exception {
        HttpResponse<String> respuesta = get("/api/productos/abc", tokenDe(CAJERO));

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json(respuesta).get("detail").asString())
                .isEqualTo("El parámetro idProducto tiene un formato inválido");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/productos", "/productos/nuevo", "/proveedores", "/proveedores/nuevo",
            "/css/variables.css", "/swagger-ui.html", "/v3/api-docs"})
    void lasJspLosEstilosYLaDocumentacionRespondenSinToken(String ruta) throws Exception {
        assertThat(get(ruta, null).statusCode()).isEqualTo(200);
    }
}

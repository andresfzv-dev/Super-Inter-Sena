package com.superinter.common.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.superinter.soporte.PruebaApi;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * Verifica que la especificación OpenAPI esté completa: un endpoint nuevo sin documentar
 * hace fallar esta prueba.
 */
class DocumentacionApiTest extends PruebaApi {

    private static final String RUTA_ESPECIFICACION = "/v3/api-docs";

    @Test
    void laInformacionGeneralYElEsquemaDeSeguridadEstanDefinidos() throws Exception {
        JsonNode especificacion = json(get(RUTA_ESPECIFICACION, null));

        assertThat(especificacion.at("/info/title").asString()).isEqualTo("Super Inter – API");
        assertThat(especificacion.at("/info/version").asString()).isEqualTo("7.0.0");
        JsonNode esquema = especificacion.at("/components/securitySchemes/bearerAuth");
        assertThat(esquema.get("type").asString()).isEqualTo("http");
        assertThat(esquema.get("scheme").asString()).isEqualTo("bearer");
    }

    @Test
    void cadaOperacionTieneResumenRequisitosYRespuestasDeError() throws Exception {
        JsonNode rutas = json(get(RUTA_ESPECIFICACION, null)).get("paths");
        SoftAssertions verificaciones = new SoftAssertions();

        assertThat(rutas.isEmpty()).isFalse();
        rutas.properties().forEach(ruta -> ruta.getValue().properties().forEach(metodo ->
                verificarOperacion(verificaciones,
                        metodo.getKey().toUpperCase() + " " + ruta.getKey(), metodo.getValue())));
        verificaciones.assertAll();
    }

    private void verificarOperacion(SoftAssertions verificaciones, String nombre, JsonNode operacion) {
        String descripcion = operacion.path("description").asString("");
        JsonNode respuestas = operacion.get("responses");
        boolean publica = operacion.has("security") && operacion.get("security").isEmpty();

        verificaciones.assertThat(operacion.path("summary").asString("")).as(nombre).isNotBlank();
        verificaciones.assertThat(descripcion).as(nombre).containsPattern("RN?F-\\d+");
        if (!publica) {
            verificaciones.assertThat(respuestas.has("401")).as(nombre + " documenta 401").isTrue();
        }
        if (!publica && !descripcion.contains("Roles: todos")) {
            verificaciones.assertThat(respuestas.has("403")).as(nombre + " documenta 403").isTrue();
        }
        respuestas.properties().stream()
                .filter(respuesta -> respuesta.getKey().startsWith("4"))
                .forEach(respuesta -> verificaciones
                        .assertThat(respuesta.getValue()
                                .at("/content/application~1problem+json/schema/$ref").asString(""))
                        .as(nombre + " " + respuesta.getKey()).endsWith("/Error"));
    }
}

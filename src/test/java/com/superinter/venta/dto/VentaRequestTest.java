package com.superinter.venta.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class VentaRequestTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void unaVentaConProductosDistintosEsValida() {
        assertThat(mensajes(venta(new LineaVentaRequest(1, 2), new LineaVentaRequest(2, 1)))).isEmpty();
    }

    @Test
    void sinLineasEsInvalida() {
        assertThat(mensajes(venta())).containsExactly("La venta debe tener al menos una línea");
        assertThat(mensajes(new VentaRequest(null))).containsExactly("La venta debe tener al menos una línea");
    }

    @Test
    void unaLineaNulaEsInvalida() {
        assertThat(mensajes(new VentaRequest(Arrays.asList((LineaVentaRequest) null))))
                .containsExactly("La línea no puede ser nula");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -3})
    void unaCantidadCeroONegativaEsInvalida(int cantidad) {
        assertThat(mensajes(venta(new LineaVentaRequest(1, cantidad))))
                .containsExactly("La cantidad debe ser mayor que cero");
    }

    @Test
    void unProductoRepetidoEsInvalido() {
        assertThat(mensajes(venta(new LineaVentaRequest(1, 1), new LineaVentaRequest(1, 2))))
                .containsExactly("Un producto no puede aparecer en más de una línea");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void unMotivoDeAnulacionVacioEsInvalido(String motivo) {
        assertThat(mensajes(new AnulacionRequest(motivo))).containsExactly("El motivo es obligatorio");
    }

    @Test
    void unMotivoDeMasDe255CaracteresEsInvalido() {
        assertThat(mensajes(new AnulacionRequest("a".repeat(255)))).isEmpty();
        assertThat(mensajes(new AnulacionRequest("a".repeat(256))))
                .containsExactly("El motivo no puede superar 255 caracteres");
    }

    private VentaRequest venta(LineaVentaRequest... lineas) {
        return new VentaRequest(List.of(lineas));
    }

    private List<String> mensajes(Object solicitud) {
        return validador.validate(solicitud).stream().map(ConstraintViolation::getMessage).toList();
    }
}

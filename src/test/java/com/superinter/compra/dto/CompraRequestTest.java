package com.superinter.compra.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CompraRequestTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void unaCompraCompletaEsValidaInclusoConCostoCero() {
        assertThat(mensajes(compra(linea(1, 10, "3200.00"), linea(2, 1, "0")))).isEmpty();
    }

    @Test
    void sinProveedorNiLineasReportaLosDosCampos() {
        assertThat(mensajes(new CompraRequest(null, List.of()))).containsExactlyInAnyOrder(
                "El proveedor es obligatorio", "La compra debe tener al menos una línea");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void unaCantidadCeroONegativaEsInvalida(int cantidad) {
        assertThat(mensajes(compra(linea(1, cantidad, "100"))))
                .containsExactly("La cantidad debe ser mayor que cero");
    }

    @Test
    void unPrecioNegativoOConTresDecimalesEsInvalido() {
        assertThat(mensajes(compra(linea(1, 1, "-1")))).containsExactly("El precio no puede ser negativo");
        assertThat(mensajes(compra(linea(1, 1, "1.005"))))
                .containsExactly("El precio admite máximo 10 dígitos enteros y 2 decimales");
    }

    @Test
    void unProductoRepetidoEsInvalido() {
        assertThat(mensajes(compra(linea(1, 1, "100"), linea(1, 2, "200"))))
                .containsExactly("Un producto no puede aparecer en más de una línea");
    }

    private CompraRequest compra(LineaCompraRequest... lineas) {
        return new CompraRequest(1, List.of(lineas));
    }

    private LineaCompraRequest linea(int idProducto, int cantidad, String precio) {
        return new LineaCompraRequest(idProducto, cantidad, new BigDecimal(precio));
    }

    private List<String> mensajes(CompraRequest solicitud) {
        return validador.validate(solicitud).stream().map(ConstraintViolation::getMessage).toList();
    }
}

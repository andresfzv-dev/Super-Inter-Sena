package com.superinter.usuario.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.superinter.usuario.domain.Rol;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CambioRolRequestTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    /** Recorre el enum para que un rol nuevo no quede fuera de la expresión de validación. */
    @ParameterizedTest
    @EnumSource(Rol.class)
    void todosLosRolesDelSistemaSonValidos(Rol rol) {
        CambioRolRequest solicitud = new CambioRolRequest(rol.name());

        assertThat(validador.validate(solicitud)).isEmpty();
        assertThat(solicitud.aRol()).isEqualTo(rol);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "gerente", "SUPERVISOR"})
    void unRolAusenteODesconocidoEsInvalido(String rol) {
        assertThat(validador.validate(new CambioRolRequest(rol))).hasSize(1);
    }
}

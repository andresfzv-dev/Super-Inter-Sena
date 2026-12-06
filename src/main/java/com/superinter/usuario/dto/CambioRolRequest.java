package com.superinter.usuario.dto;

import com.superinter.usuario.domain.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Rol nuevo de un usuario.
 *
 * <p>Se recibe como texto y no como {@link Rol}: con el enum, un valor desconocido fallaría al
 * leer el JSON, antes de las validaciones, y la respuesta no indicaría el campo ni los roles
 * permitidos.
 */
@Schema(description = "Rol nuevo de un usuario")
public record CambioRolRequest(

        @Schema(description = "Código del rol", example = "GERENTE")
        @NotNull(message = "El rol es obligatorio")
        @Pattern(regexp = "ADMINISTRADOR|GERENTE|AUXILIAR_INVENTARIOS|CAJERO|COMPRAS",
                message = "El rol debe ser ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS, CAJERO o COMPRAS")
        String rol) {

    public Rol aRol() {
        return Rol.desdeCodigo(rol);
    }
}

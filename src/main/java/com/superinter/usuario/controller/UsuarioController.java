package com.superinter.usuario.controller;

import java.util.List;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.usuario.dto.CambioRolRequest;
import com.superinter.usuario.dto.UsuarioResponse;
import com.superinter.usuario.service.TokenService;
import com.superinter.usuario.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestión de usuarios, exclusiva del administrador (RF-17, HU4). No hay eliminación porque
 * las ventas referencian al usuario que las registró.
 */
@Tag(name = "Usuarios", description = "Consulta de usuarios y cambio de rol (solo administrador)")
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final TokenService tokenService;

    @Operation(summary = "Listar los usuarios", description = "RF-17. Roles: ADMINISTRADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuarios ordenados por nombre, sin la contraseña"),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO)
    })
    @GetMapping
    public List<UsuarioResponse> listarTodos() {
        return usuarioService.listarTodos();
    }

    @Operation(summary = "Consultar un usuario", description = "RF-17. Roles: ADMINISTRADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.PARAMETRO_INVALIDO),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El usuario no existe")
    })
    @GetMapping("/{idUsuario}")
    public UsuarioResponse obtenerPorId(
            @Parameter(description = "Id del usuario", example = "1") @PathVariable int idUsuario) {
        return usuarioService.obtenerPorId(idUsuario);
    }

    @Operation(summary = "Cambiar el rol de un usuario",
            description = "RF-17 y RNF-02. El usuario debe iniciar sesión de nuevo para usar el rol nuevo. "
                    + "Roles: ADMINISTRADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario con el rol nuevo"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN),
            @ApiResponse(responseCode = "403", description = RespuestasApi.SIN_PERMISO),
            @ApiResponse(responseCode = "404", description = "El usuario no existe"),
            @ApiResponse(responseCode = "409", description = "El administrador intenta quitarse su propio rol")
    })
    @PatchMapping("/{idUsuario}/rol")
    public UsuarioResponse cambiarRol(
            @Parameter(description = "Id del usuario", example = "1") @PathVariable int idUsuario,
            @Valid @RequestBody CambioRolRequest solicitud,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt token) {
        int idSolicitante = tokenService.leerUsuario(token).idUsuario();
        return usuarioService.cambiarRol(idSolicitante, idUsuario, solicitud.aRol());
    }
}

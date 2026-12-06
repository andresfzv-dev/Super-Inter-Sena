package com.superinter.usuario.controller;

import com.superinter.common.openapi.RespuestasApi;
import com.superinter.usuario.dto.LoginRequest;
import com.superinter.usuario.dto.LoginResponse;
import com.superinter.usuario.dto.RegistroRequest;
import com.superinter.usuario.dto.RegistroResponse;
import com.superinter.usuario.dto.UsuarioResponse;
import com.superinter.usuario.service.AutenticacionService;
import com.superinter.usuario.service.TokenService;
import com.superinter.usuario.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Servicio web de registro e inicio de sesión (evidencia GA7-220501096-AA5-EV01).
 *
 * <p>El registro y el inicio de sesión son públicos. El perfil exige el token, según la
 * configuración de {@code SeguridadConfig}.
 */
@Tag(name = "Autenticación", description = "Registro, inicio de sesión y perfil")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AutenticacionController {

    private final UsuarioService usuarioService;
    private final AutenticacionService autenticacionService;
    private final TokenService tokenService;

    /**
     * Registro público. Responde 201 sin cabecera Location porque aún no existe un endpoint
     * para consultar un usuario por id (la gestión de usuarios es de una evidencia futura).
     */
    @Operation(summary = "Registrar un usuario",
            description = "RF-17 y RNF-03. Público. El usuario siempre queda con el rol CAJERO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario registrado"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    })
    @SecurityRequirements
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse registrar(@Valid @RequestBody RegistroRequest solicitud) {
        return RegistroResponse.exitoso(usuarioService.registrar(solicitud));
    }

    /**
     * Inicio de sesión. Responde 200 con "Autenticación satisfactoria" y el token, o 401 con
     * "Error en la autenticación" si el correo o la contraseña no son correctos.
     */
    @Operation(summary = "Iniciar sesión",
            description = "RNF-01. Público. Devuelve el token que exigen los demás servicios.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticación satisfactoria"),
            @ApiResponse(responseCode = "400", description = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos")
    })
    @SecurityRequirements
    @PostMapping("/login")
    public LoginResponse iniciarSesion(@Valid @RequestBody LoginRequest solicitud) {
        return autenticacionService.iniciarSesion(solicitud);
    }

    /**
     * Datos del usuario dueño del token. Spring Security ya validó la firma, el emisor y la
     * vigencia del token antes de llegar aquí; sin un token válido responde 401.
     */
    @Operation(summary = "Consultar el perfil",
            description = "RNF-01. Devuelve los datos del usuario dueño del token. Roles: todos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Datos del usuario"),
            @ApiResponse(responseCode = "401", description = RespuestasApi.SIN_TOKEN)
    })
    @GetMapping("/perfil")
    public UsuarioResponse perfil(@Parameter(hidden = true) @AuthenticationPrincipal Jwt token) {
        return tokenService.leerUsuario(token);
    }
}

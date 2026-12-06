package com.superinter.usuario.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;

import com.superinter.soporte.PruebaApi;
import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Prueba de punta a punta de la gestión de usuarios contra PostgreSQL. Verifica también que
 * el permiso UPDATE (rol) de la migración 005 sea suficiente para la aplicación.
 */
class UsuarioApiIntegracionTest extends PruebaApi {

    private Usuario administrador;
    private String token;

    @BeforeEach
    void autenticar() {
        administrador = crearUsuario(Rol.ADMINISTRADOR);
        token = tokenDe(administrador);
    }

    @Test
    void listarYConsultarNoExponenLaContrasena() throws Exception {
        HttpResponse<String> listado = get("/api/usuarios", token);
        HttpResponse<String> consulta = get(ruta(administrador), token);

        assertThat(listado.statusCode()).isEqualTo(200);
        assertThat(listado.body()).contains(administrador.getCorreo())
                .doesNotContain("contrasena").doesNotContain(administrador.getContrasenaCifrada());
        assertThat(consulta.statusCode()).isEqualTo(200);
        assertThat(json(consulta).get("rol").asString()).isEqualTo("ADMINISTRADOR");
    }

    @Test
    void cambiarRolLoGuardaEnLaBaseDeDatos() throws Exception {
        Usuario cajero = crearUsuario(Rol.CAJERO);

        HttpResponse<String> respuesta = cambiarRol(cajero, "GERENTE", token);

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(json(get(ruta(cajero), token)).get("rol").asString()).isEqualTo("GERENTE");
    }

    @Test
    void quitarseElPropioRolDeAdministradorResponde409() throws Exception {
        assertThat(cambiarRol(administrador, "CAJERO", token).statusCode()).isEqualTo(409);
        assertThat(json(get(ruta(administrador), token)).get("rol").asString()).isEqualTo("ADMINISTRADOR");
    }

    @Test
    void unTokenDeAdministradorConElRolYaRetiradoResponde403() throws Exception {
        // El token dice ADMINISTRADOR, pero en la base de datos el usuario es cajero.
        Usuario cajero = crearUsuario(Rol.CAJERO);
        String tokenAnterior = tokenDe(cajero.toBuilder().rol(Rol.ADMINISTRADOR).build());

        assertThat(cambiarRol(administrador, "CAJERO", tokenAnterior).statusCode()).isEqualTo(403);
    }

    @Test
    void unRolInvalidoResponde400ConElErrorDelCampo() throws Exception {
        HttpResponse<String> respuesta = cambiarRol(administrador, "SUPERVISOR", token);

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json(respuesta).get("errores").get("rol").asString()).startsWith("El rol debe ser");
    }

    @Test
    void unUsuarioInexistenteResponde404() throws Exception {
        assertThat(get("/api/usuarios/" + ID_INEXISTENTE, token).statusCode()).isEqualTo(404);
    }

    private String ruta(Usuario usuario) {
        return "/api/usuarios/" + usuario.getIdUsuario();
    }

    private HttpResponse<String> cambiarRol(Usuario usuario, String rol, String token) throws Exception {
        return enviar("PATCH", ruta(usuario) + "/rol", "{\"rol\": \"" + rol + "\"}", token);
    }
}

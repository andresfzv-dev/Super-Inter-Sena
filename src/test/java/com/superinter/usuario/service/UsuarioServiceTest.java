package com.superinter.usuario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.superinter.common.exception.ConflictoException;
import com.superinter.common.exception.RecursoNoEncontradoException;
import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;
import com.superinter.usuario.dto.RegistroRequest;
import com.superinter.usuario.dto.UsuarioResponse;
import com.superinter.usuario.repository.UsuarioRepositoryEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UsuarioServiceTest {

    private static final String CONTRASENA = "Clave-Segura-2026";

    // Costo 4 (el mínimo) en lugar de 10: el algoritmo es el mismo y las pruebas son más rápidas.
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private UsuarioRepositoryEnMemoria repositorio;
    private UsuarioService usuarioService;

    @BeforeEach
    void configurar() {
        repositorio = new UsuarioRepositoryEnMemoria();
        usuarioService = new UsuarioService(repositorio, passwordEncoder);
    }

    @Test
    void registrarAsignaIdYElRolCajero() {
        UsuarioResponse registrado = usuarioService.registrar(solicitud("ana.perez@ejemplo.com"));

        assertThat(registrado.idUsuario()).isNotNull();
        assertThat(registrado.nombre()).isEqualTo("Ana Pérez");
        assertThat(registrado.correo()).isEqualTo("ana.perez@ejemplo.com");
        assertThat(registrado.rol()).isEqualTo(Rol.CAJERO);
    }

    @Test
    void registrarGuardaLaContrasenaCifradaConBcrypt() {
        usuarioService.registrar(solicitud("ana.perez@ejemplo.com"));

        Usuario guardado = repositorio.buscarPorCorreo("ana.perez@ejemplo.com").orElseThrow();
        assertThat(guardado.getContrasenaCifrada())
                .isNotEqualTo(CONTRASENA)
                .startsWith("$2a$");
        assertThat(passwordEncoder.matches(CONTRASENA, guardado.getContrasenaCifrada())).isTrue();
        assertThat(passwordEncoder.matches("otra-contrasena", guardado.getContrasenaCifrada())).isFalse();
    }

    @Test
    void registrarConCorreoExistenteEnOtrasMayusculasLanzaConflicto() {
        usuarioService.registrar(solicitud("ana.perez@ejemplo.com"));

        // La solicitud normaliza el correo, así que llega al servicio en minúsculas.
        assertThatThrownBy(() -> usuarioService.registrar(solicitud("  ANA.Perez@Ejemplo.com ")))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Ya existe un usuario registrado con el correo ana.perez@ejemplo.com");
    }

    @Test
    void cambiarRolActualizaElRolDelUsuario() {
        int idAdministrador = guardar("admin@ejemplo.com", Rol.ADMINISTRADOR);
        int idUsuario = guardar("ana@ejemplo.com", Rol.CAJERO);

        UsuarioResponse actualizado = usuarioService.cambiarRol(idAdministrador, idUsuario, Rol.GERENTE);

        assertThat(actualizado.rol()).isEqualTo(Rol.GERENTE);
        assertThat(usuarioService.obtenerPorId(idUsuario).rol()).isEqualTo(Rol.GERENTE);
    }

    @Test
    void elAdministradorNoPuedeQuitarseSuPropioRol() {
        int idAdministrador = guardar("admin@ejemplo.com", Rol.ADMINISTRADOR);

        assertThatThrownBy(() -> usuarioService.cambiarRol(idAdministrador, idAdministrador, Rol.CAJERO))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Un administrador no puede quitarse a sí mismo el rol de administrador");
        assertThat(usuarioService.obtenerPorId(idAdministrador).rol()).isEqualTo(Rol.ADMINISTRADOR);
    }

    @Test
    void dosAdministradoresNoPuedenQuitarseElRolEntreSi() {
        int idPrimero = guardar("admin1@ejemplo.com", Rol.ADMINISTRADOR);
        int idSegundo = guardar("admin2@ejemplo.com", Rol.ADMINISTRADOR);
        usuarioService.cambiarRol(idPrimero, idSegundo, Rol.CAJERO);

        // El segundo aún tendría un token vigente con el rol ADMINISTRADOR.
        assertThatThrownBy(() -> usuarioService.cambiarRol(idSegundo, idPrimero, Rol.CAJERO))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(usuarioService.obtenerPorId(idPrimero).rol()).isEqualTo(Rol.ADMINISTRADOR);
    }

    @Test
    void cambiarRolDeUnUsuarioInexistenteLanzaNoEncontrado() {
        int idAdministrador = guardar("admin@ejemplo.com", Rol.ADMINISTRADOR);

        assertThatThrownBy(() -> usuarioService.cambiarRol(idAdministrador, 99, Rol.GERENTE))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    private int guardar(String correo, Rol rol) {
        return repositorio.guardar(Usuario.builder().nombre("Prueba").correo(correo).rol(rol).build())
                .getIdUsuario();
    }

    private RegistroRequest solicitud(String correo) {
        return new RegistroRequest("Ana Pérez", correo, CONTRASENA);
    }
}

package com.superinter.usuario.service;

import java.util.List;

import com.superinter.common.exception.ConflictoException;
import com.superinter.common.exception.RecursoNoEncontradoException;
import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;
import com.superinter.usuario.dto.RegistroRequest;
import com.superinter.usuario.dto.UsuarioResponse;
import com.superinter.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de la gestión de usuarios (RF-17, HU4): el registro público y, para el
 * administrador, la consulta y el cambio de rol.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioService {

    /**
     * Rol que recibe todo usuario registrado por el endpoint público. Es el de menos
     * permisos sobre la configuración del sistema; cambiarlo es tarea del administrador
     * (regla de negocio 3, HU4).
     */
    static final Rol ROL_REGISTRO_PUBLICO = Rol.CAJERO;

    private static final String RECURSO = "Usuario";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Registra un usuario con la contraseña cifrada con BCrypt (RNF-03).
     *
     * @throws ConflictoException si el correo ya está registrado
     */
    public UsuarioResponse registrar(RegistroRequest solicitud) {
        // Verificación previa para responder con un mensaje claro en el caso normal. Si dos
        // registros simultáneos la superan, la restricción única de la base de datos rechaza
        // el segundo y el repositorio lanza el mismo conflicto.
        if (usuarioRepository.existePorCorreo(solicitud.correo())) {
            throw new ConflictoException("Ya existe un usuario registrado con el correo " + solicitud.correo());
        }

        Usuario usuario = Usuario.builder()
                .nombre(solicitud.nombre())
                .correo(solicitud.correo())
                .contrasenaCifrada(passwordEncoder.encode(solicitud.contrasena()))
                .rol(ROL_REGISTRO_PUBLICO)
                .build();

        Usuario guardado = usuarioRepository.guardar(usuario);

        // RNF-04: registro de actividad. Solo el id: el log no debe tener datos sensibles.
        log.info("Usuario registrado: idUsuario={}", guardado.getIdUsuario());
        return UsuarioResponse.desde(guardado);
    }

    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.listarTodos().stream()
                .map(UsuarioResponse::desde)
                .toList();
    }

    public UsuarioResponse obtenerPorId(int idUsuario) {
        return usuarioRepository.buscarPorId(idUsuario)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException(RECURSO, idUsuario));
    }

    /**
     * Cambia el rol de un usuario (RF-17, RNF-02).
     *
     * <p>El sistema siempre debe conservar un administrador. Por eso nadie puede quitarse a sí
     * mismo ese rol y, además, se verifica en la base de datos que el solicitante aún lo
     * tenga: su token conserva el rol anterior hasta que vence, y sin esta verificación dos
     * administradores podrían quitarse el rol entre sí.
     *
     * @param idSolicitante usuario autenticado que hace el cambio, tomado del token
     * @throws AccessDeniedException        si el solicitante ya no es administrador
     * @throws RecursoNoEncontradoException si el usuario no existe
     * @throws ConflictoException           si el administrador intenta quitarse su propio rol
     */
    @Transactional
    public UsuarioResponse cambiarRol(int idSolicitante, int idUsuario, Rol rolNuevo) {
        List<Usuario> bloqueados = usuarioRepository.buscarYBloquear(idSolicitante, idUsuario);

        boolean solicitanteEsAdministrador = bloqueados.stream()
                .anyMatch(usuario -> usuario.getIdUsuario() == idSolicitante
                        && usuario.getRol() == Rol.ADMINISTRADOR);
        if (!solicitanteEsAdministrador) {
            log.warn("Acceso denegado: idUsuario={} intentó cambiar un rol y ya no es administrador", idSolicitante);
            throw new AccessDeniedException("El solicitante ya no es administrador");
        }

        Usuario usuario = bloqueados.stream()
                .filter(bloqueado -> bloqueado.getIdUsuario() == idUsuario)
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException(RECURSO, idUsuario));

        if (idSolicitante == idUsuario && rolNuevo != Rol.ADMINISTRADOR) {
            throw new ConflictoException("Un administrador no puede quitarse a sí mismo el rol de administrador");
        }

        usuarioRepository.actualizarRol(idUsuario, rolNuevo);

        // RNF-04: quién cambió a quién y qué cambió.
        log.info("Rol cambiado: idAdministrador={}, idUsuario={}, rolAnterior={}, rolNuevo={}",
                idSolicitante, idUsuario, usuario.getRol(), rolNuevo);
        return UsuarioResponse.desde(usuario.toBuilder().rol(rolNuevo).build());
    }
}

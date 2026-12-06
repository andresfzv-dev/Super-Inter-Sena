package com.superinter.usuario.repository;

import java.util.List;
import java.util.Optional;

import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;

/**
 * Operaciones de acceso a datos de los usuarios. De un usuario existente solo se modifica el
 * rol y no hay eliminación: las ventas referencian a los usuarios, y la aplicación solo
 * tiene SELECT, INSERT y UPDATE (rol) sobre la tabla (migraciones 003 y 005).
 *
 * <p>Los correos se reciben ya normalizados (sin espacios y en minúsculas); la
 * normalización es responsabilidad de los DTO y servicios.
 */
public interface UsuarioRepository {

    /**
     * Inserta el usuario y devuelve una nueva instancia con el identificador generado.
     *
     * @throws com.superinter.common.exception.ConflictoException si el correo ya está registrado
     */
    Usuario guardar(Usuario usuario);

    Optional<Usuario> buscarPorCorreo(String correo);

    boolean existePorCorreo(String correo);

    /** Devuelve todos los usuarios, ordenados por nombre. */
    List<Usuario> listarTodos();

    Optional<Usuario> buscarPorId(int idUsuario);

    /**
     * Busca los usuarios indicados y bloquea sus filas hasta que termine la transacción, para
     * que su rol no cambie entre la verificación y la actualización. Los que no existen no
     * aparecen en el resultado.
     */
    List<Usuario> buscarYBloquear(int idUsuario, int otroIdUsuario);

    /**
     * @return {@code false} si no existe un usuario con ese identificador
     */
    boolean actualizarRol(int idUsuario, Rol rol);
}

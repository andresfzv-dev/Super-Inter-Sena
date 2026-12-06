package com.superinter.common.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.jdbc.datasource.DataSourceUtils;

/**
 * Conexión JDBC que respeta las transacciones de Spring ({@code @Transactional}).
 *
 * <p>Una venta o una compra escribe en varias tablas, desde repositorios distintos, y debe
 * ser atómica. Para eso todos deben usar la misma conexión: la que abrió el
 * {@code DataSourceTransactionManager} al entrar al método del servicio. Con
 * {@code dataSource.getConnection()} cada repositorio tomaría otra conexión del pool, que
 * confirmaría sus cambios por su cuenta y no se revertiría si una línea posterior falla.
 *
 * <p>{@link DataSourceUtils} entrega la conexión de la transacción activa o, si no hay
 * ninguna, una nueva del pool. Se envuelve en un {@link AutoCloseable} para conservar el
 * try-with-resources de los repositorios: al cerrar este objeto, la conexión solo vuelve al
 * pool si no pertenece a una transacción. Cerrar la conexión directamente terminaría la
 * transacción antes de tiempo.
 */
public final class ConexionJdbc implements AutoCloseable {

    private final DataSource dataSource;
    private final Connection conexion;

    private ConexionJdbc(DataSource dataSource, Connection conexion) {
        this.dataSource = dataSource;
        this.conexion = conexion;
    }

    /**
     * Usa {@code doGetConnection}, la misma operación de {@code getConnection} pero con
     * {@link SQLException}, para que los repositorios traduzcan una falla de conexión a
     * {@code AccesoDatosException} en el mismo bloque catch que los demás errores.
     */
    public static ConexionJdbc abrir(DataSource dataSource) throws SQLException {
        return new ConexionJdbc(dataSource, DataSourceUtils.doGetConnection(dataSource));
    }

    public PreparedStatement prepareStatement(String sql) throws SQLException {
        return conexion.prepareStatement(sql);
    }

    public PreparedStatement prepareStatement(String sql, String[] columnasGeneradas) throws SQLException {
        return conexion.prepareStatement(sql, columnasGeneradas);
    }

    @Override
    public void close() {
        DataSourceUtils.releaseConnection(conexion, dataSource);
    }
}

package com.superinter.venta.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import com.superinter.common.exception.AccesoDatosException;
import com.superinter.common.exception.ConflictoException;
import com.superinter.common.jdbc.ConexionJdbc;
import com.superinter.venta.domain.DetalleVenta;
import com.superinter.venta.domain.EstadoVenta;
import com.superinter.venta.domain.Venta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implementación de {@link VentaRepository} con JDBC puro.
 * La conexión se obtiene con {@link ConexionJdbc} para participar en las transacciones.
 */
@Repository
@RequiredArgsConstructor
public class JdbcVentaRepository implements VentaRepository {

    private static final String VIOLACION_LLAVE_FORANEA = "23503";

    private static final String[] COLUMNAS_GENERADAS = {"id_venta"};

    // La fecha y el estado los asigna la base de datos (CURRENT_DATE y REGISTRADA).
    private static final String SQL_INSERTAR = "INSERT INTO ventas (id_usuario) VALUES (?)";

    private static final String SQL_INSERTAR_DETALLE = """
            INSERT INTO detalle_ventas (id_venta, id_producto, cantidad, precio)
            VALUES (?, ?, ?, ?)
            """;

    // La condición sobre el estado evita que dos anulaciones simultáneas devuelvan el stock
    // dos veces: la segunda no actualiza ninguna fila.
    private static final String SQL_ANULAR = """
            UPDATE ventas
            SET estado = 'ANULADA', fecha_anulacion = now(), motivo_anulacion = ?, id_usuario_anulacion = ?
            WHERE id_venta = ? AND estado = 'REGISTRADA'
            """;

    // Cabecera y detalle en una sola consulta: evita una consulta adicional por cada venta.
    private static final String SQL_SELECCION_BASE = """
            SELECT v.id_venta, v.fecha, v.estado, v.id_usuario, u.nombre AS nombre_usuario,
                   v.fecha_anulacion, v.motivo_anulacion, v.id_usuario_anulacion,
                   d.id_producto, p.codigo, p.nombre AS nombre_producto, d.cantidad, d.precio
            FROM ventas v
            JOIN usuarios u ON u.id_usuario = v.id_usuario
            JOIN detalle_ventas d ON d.id_venta = v.id_venta
            JOIN productos p ON p.id_producto = d.id_producto
            """;

    private static final String SQL_ORDEN = " ORDER BY v.fecha DESC, v.id_venta DESC, d.id_detalle";

    private final DataSource dataSource;

    @Override
    public int guardar(Venta venta) {
        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(SQL_INSERTAR, COLUMNAS_GENERADAS)) {

            statement.setInt(1, venta.getIdUsuario());
            statement.executeUpdate();

            try (ResultSet llavesGeneradas = statement.getGeneratedKeys()) {
                llavesGeneradas.next();
                int idVenta = llavesGeneradas.getInt(1);
                insertarDetalles(connection, idVenta, venta.getDetalles());
                return idVenta;
            }

        } catch (SQLException excepcion) {
            // Un token vigente puede ser de un usuario que ya no está en la base de datos.
            if (VIOLACION_LLAVE_FORANEA.equals(excepcion.getSQLState())) {
                throw new ConflictoException("El usuario o un producto de la venta ya no existe");
            }
            throw new AccesoDatosException("Error al guardar la venta", excepcion);
        }
    }

    private void insertarDetalles(ConexionJdbc connection, int idVenta, List<DetalleVenta> detalles)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERTAR_DETALLE)) {
            for (DetalleVenta detalle : detalles) {
                statement.setInt(1, idVenta);
                statement.setInt(2, detalle.getIdProducto());
                statement.setInt(3, detalle.getCantidad());
                statement.setBigDecimal(4, detalle.getPrecio());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    @Override
    public Optional<Venta> buscarPorId(int idVenta) {
        return consultar(List.of("v.id_venta = ?"), List.of(idVenta)).stream().findFirst();
    }

    @Override
    public List<Venta> buscar(LocalDate desde, LocalDate hasta, EstadoVenta estado) {
        List<String> condiciones = new ArrayList<>();
        List<Object> parametros = new ArrayList<>();

        if (desde != null) {
            condiciones.add("v.fecha >= ?");
            parametros.add(desde);
        }
        if (hasta != null) {
            condiciones.add("v.fecha <= ?");
            parametros.add(hasta);
        }
        if (estado != null) {
            condiciones.add("v.estado = ?");
            parametros.add(estado.name());
        }
        return consultar(condiciones, parametros);
    }

    @Override
    public boolean anular(int idVenta, String motivo, int idUsuarioAnulacion) {
        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(SQL_ANULAR)) {

            statement.setString(1, motivo);
            statement.setInt(2, idUsuarioAnulacion);
            statement.setInt(3, idVenta);
            return statement.executeUpdate() > 0;

        } catch (SQLException excepcion) {
            if (VIOLACION_LLAVE_FORANEA.equals(excepcion.getSQLState())) {
                throw new ConflictoException("El usuario que anula la venta ya no existe");
            }
            throw new AccesoDatosException("Error al anular la venta con id " + idVenta, excepcion);
        }
    }

    private List<Venta> consultar(List<String> condiciones, List<Object> parametros) {
        String sql = SQL_SELECCION_BASE
                + (condiciones.isEmpty() ? "" : "WHERE " + String.join(" AND ", condiciones))
                + SQL_ORDEN;

        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int indice = 0; indice < parametros.size(); indice++) {
                statement.setObject(indice + 1, parametros.get(indice));
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                return agruparPorVenta(resultSet);
            }

        } catch (SQLException excepcion) {
            throw new AccesoDatosException("Error al consultar las ventas", excepcion);
        }
    }

    /**
     * Cada fila trae una línea con los datos de su venta repetidos. LinkedHashMap conserva el
     * orden de la consulta.
     */
    private List<Venta> agruparPorVenta(ResultSet resultSet) throws SQLException {
        Map<Integer, Venta> ventas = new LinkedHashMap<>();
        while (resultSet.next()) {
            int idVenta = resultSet.getInt("id_venta");
            if (!ventas.containsKey(idVenta)) {
                ventas.put(idVenta, mapearVenta(resultSet));
            }
            ventas.get(idVenta).getDetalles().add(mapearDetalle(resultSet));
        }
        return List.copyOf(ventas.values());
    }

    private Venta mapearVenta(ResultSet resultSet) throws SQLException {
        return Venta.builder()
                .idVenta(resultSet.getInt("id_venta"))
                .fecha(resultSet.getObject("fecha", LocalDate.class))
                .estado(EstadoVenta.valueOf(resultSet.getString("estado")))
                .idUsuario(resultSet.getInt("id_usuario"))
                .nombreUsuario(resultSet.getString("nombre_usuario"))
                .detalles(new ArrayList<>())
                .fechaAnulacion(mapearInstante(resultSet.getObject("fecha_anulacion", OffsetDateTime.class)))
                .motivoAnulacion(resultSet.getString("motivo_anulacion"))
                .idUsuarioAnulacion(resultSet.getObject("id_usuario_anulacion", Integer.class))
                .build();
    }

    private Instant mapearInstante(OffsetDateTime fecha) {
        return fecha == null ? null : fecha.toInstant();
    }

    private DetalleVenta mapearDetalle(ResultSet resultSet) throws SQLException {
        return DetalleVenta.builder()
                .idProducto(resultSet.getInt("id_producto"))
                .codigoProducto(resultSet.getString("codigo"))
                .nombreProducto(resultSet.getString("nombre_producto"))
                .cantidad(resultSet.getInt("cantidad"))
                .precio(resultSet.getBigDecimal("precio"))
                .build();
    }
}

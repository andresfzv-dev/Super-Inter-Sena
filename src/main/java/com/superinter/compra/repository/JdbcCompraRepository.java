package com.superinter.compra.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import com.superinter.common.exception.AccesoDatosException;
import com.superinter.common.exception.ConflictoException;
import com.superinter.common.jdbc.ConexionJdbc;
import com.superinter.compra.domain.Compra;
import com.superinter.compra.domain.DetalleCompra;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implementación de {@link CompraRepository} con JDBC puro.
 * La conexión se obtiene con {@link ConexionJdbc} para participar en las transacciones.
 */
@Repository
@RequiredArgsConstructor
public class JdbcCompraRepository implements CompraRepository {

    private static final String VIOLACION_LLAVE_FORANEA = "23503";

    private static final String[] COLUMNAS_GENERADAS = {"id_compra", "fecha"};

    // La fecha la asigna la base de datos (DEFAULT CURRENT_DATE).
    private static final String SQL_INSERTAR = "INSERT INTO compras (id_proveedor) VALUES (?)";

    private static final String SQL_INSERTAR_DETALLE = """
            INSERT INTO detalle_compras (id_compra, id_producto, cantidad, precio)
            VALUES (?, ?, ?, ?)
            """;

    // Cabecera y detalle en una sola consulta: evita una consulta adicional por cada compra.
    private static final String SQL_SELECCION_BASE = """
            SELECT c.id_compra, c.fecha, c.id_proveedor, pr.nombre AS nombre_proveedor,
                   d.id_producto, p.codigo, p.nombre AS nombre_producto, d.cantidad, d.precio
            FROM compras c
            JOIN proveedores pr ON pr.id_proveedor = c.id_proveedor
            JOIN detalle_compras d ON d.id_compra = c.id_compra
            JOIN productos p ON p.id_producto = d.id_producto
            """;

    private static final String SQL_ORDEN = " ORDER BY c.fecha DESC, c.id_compra DESC, d.id_detalle";

    private final DataSource dataSource;

    @Override
    public Compra guardar(Compra compra) {
        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(SQL_INSERTAR, COLUMNAS_GENERADAS)) {

            statement.setInt(1, compra.getIdProveedor());
            statement.executeUpdate();

            try (ResultSet llavesGeneradas = statement.getGeneratedKeys()) {
                llavesGeneradas.next();
                Compra guardada = compra.toBuilder()
                        .idCompra(llavesGeneradas.getInt("id_compra"))
                        .fecha(llavesGeneradas.getObject("fecha", LocalDate.class))
                        .build();
                insertarDetalles(connection, guardada);
                return guardada;
            }

        } catch (SQLException excepcion) {
            // Cubre el caso en que el proveedor o un producto se elimina mientras se registra.
            if (VIOLACION_LLAVE_FORANEA.equals(excepcion.getSQLState())) {
                throw new ConflictoException("El proveedor o un producto de la compra ya no existe");
            }
            throw new AccesoDatosException("Error al guardar la compra", excepcion);
        }
    }

    private void insertarDetalles(ConexionJdbc connection, Compra compra) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERTAR_DETALLE)) {
            for (DetalleCompra detalle : compra.getDetalles()) {
                statement.setInt(1, compra.getIdCompra());
                statement.setInt(2, detalle.getIdProducto());
                statement.setInt(3, detalle.getCantidad());
                statement.setBigDecimal(4, detalle.getPrecio());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    @Override
    public Optional<Compra> buscarPorId(int idCompra) {
        return consultar(List.of("c.id_compra = ?"), List.of(idCompra)).stream().findFirst();
    }

    @Override
    public List<Compra> buscar(LocalDate desde, LocalDate hasta, Integer idProveedor) {
        List<String> condiciones = new ArrayList<>();
        List<Object> parametros = new ArrayList<>();

        if (desde != null) {
            condiciones.add("c.fecha >= ?");
            parametros.add(desde);
        }
        if (hasta != null) {
            condiciones.add("c.fecha <= ?");
            parametros.add(hasta);
        }
        if (idProveedor != null) {
            condiciones.add("c.id_proveedor = ?");
            parametros.add(idProveedor);
        }
        return consultar(condiciones, parametros);
    }

    private List<Compra> consultar(List<String> condiciones, List<Object> parametros) {
        String sql = SQL_SELECCION_BASE
                + (condiciones.isEmpty() ? "" : "WHERE " + String.join(" AND ", condiciones))
                + SQL_ORDEN;

        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int indice = 0; indice < parametros.size(); indice++) {
                statement.setObject(indice + 1, parametros.get(indice));
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                return agruparPorCompra(resultSet);
            }

        } catch (SQLException excepcion) {
            throw new AccesoDatosException("Error al consultar las compras", excepcion);
        }
    }

    /**
     * Cada fila trae una línea con los datos de su compra repetidos. LinkedHashMap conserva el
     * orden de la consulta.
     */
    private List<Compra> agruparPorCompra(ResultSet resultSet) throws SQLException {
        Map<Integer, Compra> compras = new LinkedHashMap<>();
        while (resultSet.next()) {
            int idCompra = resultSet.getInt("id_compra");
            if (!compras.containsKey(idCompra)) {
                compras.put(idCompra, mapearCompra(resultSet));
            }
            compras.get(idCompra).getDetalles().add(mapearDetalle(resultSet));
        }
        return List.copyOf(compras.values());
    }

    private Compra mapearCompra(ResultSet resultSet) throws SQLException {
        return Compra.builder()
                .idCompra(resultSet.getInt("id_compra"))
                .fecha(resultSet.getObject("fecha", LocalDate.class))
                .idProveedor(resultSet.getInt("id_proveedor"))
                .nombreProveedor(resultSet.getString("nombre_proveedor"))
                .detalles(new ArrayList<>())
                .build();
    }

    private DetalleCompra mapearDetalle(ResultSet resultSet) throws SQLException {
        return DetalleCompra.builder()
                .idProducto(resultSet.getInt("id_producto"))
                .codigoProducto(resultSet.getString("codigo"))
                .nombreProducto(resultSet.getString("nombre_producto"))
                .cantidad(resultSet.getInt("cantidad"))
                .precio(resultSet.getBigDecimal("precio"))
                .build();
    }
}

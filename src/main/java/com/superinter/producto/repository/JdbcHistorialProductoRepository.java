package com.superinter.producto.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import com.superinter.common.exception.AccesoDatosException;
import com.superinter.common.jdbc.ConexionJdbc;
import com.superinter.producto.domain.TipoMovimiento;
import com.superinter.producto.dto.MovimientoProductoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Consulta del historial de un producto con JDBC puro. Une las compras y las ventas en la
 * base de datos para ordenarlas juntas; es de solo lectura.
 */
@Repository
@RequiredArgsConstructor
public class JdbcHistorialProductoRepository {

    // Las compras y las ventas solo guardan el día. En un mismo día se listan primero las
    // compras, luego las ventas y al final las anulaciones (columna orden).
    private static final String SQL_HISTORIAL = """
            SELECT 'COMPRA' AS tipo, 1 AS orden, c.fecha, d.cantidad, d.precio, c.id_compra AS referencia
            FROM detalle_compras d
            JOIN compras c ON c.id_compra = d.id_compra
            WHERE d.id_producto = ?
            UNION ALL
            SELECT 'VENTA', 2, v.fecha, d.cantidad, d.precio, v.id_venta
            FROM detalle_ventas d
            JOIN ventas v ON v.id_venta = d.id_venta
            WHERE d.id_producto = ?
            UNION ALL
            SELECT 'ANULACION', 3, v.fecha_anulacion::date, d.cantidad, d.precio, v.id_venta
            FROM detalle_ventas d
            JOIN ventas v ON v.id_venta = d.id_venta
            WHERE d.id_producto = ? AND v.estado = 'ANULADA'
            ORDER BY fecha, orden, referencia
            """;

    private final DataSource dataSource;

    /** Movimientos del producto, del más antiguo al más reciente. */
    public List<MovimientoProductoResponse> consultar(int idProducto) {
        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(SQL_HISTORIAL)) {

            statement.setInt(1, idProducto);
            statement.setInt(2, idProducto);
            statement.setInt(3, idProducto);

            try (ResultSet resultSet = statement.executeQuery()) {
                List<MovimientoProductoResponse> movimientos = new ArrayList<>();
                while (resultSet.next()) {
                    movimientos.add(new MovimientoProductoResponse(
                            TipoMovimiento.valueOf(resultSet.getString("tipo")),
                            resultSet.getObject("fecha", LocalDate.class),
                            resultSet.getInt("cantidad"),
                            resultSet.getBigDecimal("precio"),
                            resultSet.getInt("referencia")));
                }
                return movimientos;
            }

        } catch (SQLException excepcion) {
            throw new AccesoDatosException(
                    "Error al consultar el historial del producto con id " + idProducto, excepcion);
        }
    }
}

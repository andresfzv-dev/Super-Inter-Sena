package com.superinter.reporte.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import com.superinter.common.exception.AccesoDatosException;
import com.superinter.common.jdbc.ConexionJdbc;
import com.superinter.reporte.dto.ProductoReporteResponse;
import com.superinter.reporte.dto.VentasDiariasResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Consultas de los reportes con JDBC puro. Lee tablas de varios módulos porque la base de
 * datos calcula los totales y filtros sin traer todas las filas a la aplicación (RNF-06).
 * Solo lee: no aplica ni duplica reglas de negocio de esos módulos.
 */
@Repository
@RequiredArgsConstructor
public class JdbcReporteRepository {

    // DISTINCT porque el JOIN repite la venta por cada línea del detalle.
    private static final String SQL_VENTAS_DIARIAS = """
            SELECT COUNT(DISTINCT v.id_venta) FILTER (WHERE v.estado = 'REGISTRADA') AS registradas,
                   COUNT(DISTINCT v.id_venta) FILTER (WHERE v.estado = 'ANULADA') AS anuladas,
                   COALESCE(SUM(d.cantidad * d.precio) FILTER (WHERE v.estado = 'REGISTRADA'), 0) AS total
            FROM ventas v
            JOIN detalle_ventas d ON d.id_venta = v.id_venta
            WHERE v.fecha = ?
            """;

    private static final String SQL_SELECCION_PRODUCTOS = """
            SELECT p.id_producto, p.codigo, p.nombre, c.nombre AS categoria, p.stock, p.fecha_vencimiento
            FROM productos p
            JOIN categorias c ON c.id_categoria = p.id_categoria
            """;

    private static final String SQL_STOCK_BAJO =
            SQL_SELECCION_PRODUCTOS + "WHERE p.stock <= ? ORDER BY p.stock, p.nombre";

    private static final String SQL_PROXIMOS_A_VENCER =
            SQL_SELECCION_PRODUCTOS + "WHERE p.fecha_vencimiento BETWEEN ? AND ? ORDER BY p.fecha_vencimiento, p.nombre";

    private final DataSource dataSource;

    public VentasDiariasResponse consultarVentasDiarias(LocalDate fecha) {
        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(SQL_VENTAS_DIARIAS)) {

            statement.setObject(1, fecha);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return new VentasDiariasResponse(
                        fecha,
                        resultSet.getInt("registradas"),
                        resultSet.getInt("anuladas"),
                        resultSet.getBigDecimal("total"));
            }

        } catch (SQLException excepcion) {
            throw new AccesoDatosException("Error al consultar las ventas del día " + fecha, excepcion);
        }
    }

    /** Productos con stock menor o igual al umbral, incluidos los agotados. */
    public List<ProductoReporteResponse> consultarStockBajo(int umbral) {
        return consultarProductos(SQL_STOCK_BAJO, umbral);
    }

    /** Productos que vencen en el rango, con las dos fechas incluidas. */
    public List<ProductoReporteResponse> consultarProximosAVencer(LocalDate desde, LocalDate hasta) {
        return consultarProductos(SQL_PROXIMOS_A_VENCER, desde, hasta);
    }

    private List<ProductoReporteResponse> consultarProductos(String sql, Object... parametros) {
        try (ConexionJdbc connection = ConexionJdbc.abrir(dataSource);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int indice = 0; indice < parametros.length; indice++) {
                statement.setObject(indice + 1, parametros[indice]);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                List<ProductoReporteResponse> productos = new ArrayList<>();
                while (resultSet.next()) {
                    productos.add(new ProductoReporteResponse(
                            resultSet.getInt("id_producto"),
                            resultSet.getString("codigo"),
                            resultSet.getString("nombre"),
                            resultSet.getString("categoria"),
                            resultSet.getInt("stock"),
                            resultSet.getObject("fecha_vencimiento", LocalDate.class)));
                }
                return productos;
            }

        } catch (SQLException excepcion) {
            throw new AccesoDatosException("Error al consultar el reporte de productos", excepcion);
        }
    }
}

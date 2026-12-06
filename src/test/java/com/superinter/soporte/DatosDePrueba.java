package com.superinter.soporte;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javax.sql.DataSource;

import com.superinter.categoria.domain.Categoria;
import com.superinter.producto.domain.Producto;
import com.superinter.proveedor.domain.Proveedor;
import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;

/**
 * Datos que comparten las pruebas contra PostgreSQL. Todos usan los prefijos TEST- y test-,
 * los únicos que borra la función eliminar_datos_de_prueba() de la migración 006.
 */
public final class DatosDePrueba {

    private DatosDePrueba() {
    }

    /** La aplicación no tiene DELETE sobre ventas, compras ni usuarios; la función sí. */
    public static void eliminar(DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT eliminar_datos_de_prueba()")) {
            statement.execute();
        }
    }

    public static Usuario usuario(Rol rol) {
        return Usuario.builder()
                .nombre("Prueba " + rol.getNombreVisible())
                .correo("test-" + rol.name().toLowerCase() + "@ejemplo.com")
                .contrasenaCifrada("hash-de-prueba")
                .rol(rol)
                .build();
    }

    public static Producto producto(String sufijoCodigo, String precio, int stock, Categoria categoria) {
        return Producto.builder()
                .codigo("TEST-" + sufijoCodigo)
                .nombre("Producto " + sufijoCodigo)
                .precio(new BigDecimal(precio))
                .stock(stock)
                .categoria(categoria)
                .build();
    }

    public static Proveedor proveedor(String sufijoNombre) {
        return Proveedor.builder().nombre("TEST-" + sufijoNombre).build();
    }
}

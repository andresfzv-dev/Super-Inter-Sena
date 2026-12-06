-- =====================================================================
-- Usuario de la aplicación con mínimo privilegio
-- La contraseña se recibe como variable de psql (app_password);
-- nunca se escribe en este archivo.
-- =====================================================================

\set ON_ERROR_STOP on

CREATE ROLE super_inter_app WITH LOGIN PASSWORD :'app_password';

GRANT CONNECT ON DATABASE "super-inter" TO super_inter_app;
GRANT USAGE ON SCHEMA public TO super_inter_app;

-- Módulo de productos: CRUD completo
GRANT SELECT, INSERT, UPDATE, DELETE ON productos TO super_inter_app;
GRANT USAGE ON SEQUENCE productos_id_producto_seq TO super_inter_app;

-- Categorías: solo lectura
GRANT SELECT ON categorias TO super_inter_app;


-- Módulo de proveedores: CRUD completo (migración 002)
GRANT SELECT, INSERT, UPDATE, DELETE ON proveedores TO super_inter_app;
GRANT USAGE ON SEQUENCE proveedores_id_proveedor_seq TO super_inter_app;

-- Módulo de usuarios: registro e inicio de sesión (migración 003) y cambio de rol por el
-- administrador (migración 005). Sin DELETE y con UPDATE solo sobre el rol, por mínimo
-- privilegio.
GRANT SELECT, INSERT ON usuarios TO super_inter_app;
GRANT UPDATE (rol) ON usuarios TO super_inter_app;
GRANT USAGE ON SEQUENCE usuarios_id_usuario_seq TO super_inter_app;

-- Limpieza de usuarios de prueba (migración 004). schema.sql se exporta sin privilegios,
-- así que la función llega con EXECUTE para PUBLIC y aquí se restringe a la aplicación.
REVOKE EXECUTE ON FUNCTION eliminar_usuarios_de_prueba() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION eliminar_usuarios_de_prueba() TO super_inter_app;

-- Módulos de ventas y compras (migración 005). Sin DELETE: una venta se anula y una compra
-- se conserva. El UPDATE de ventas se limita a las columnas de la anulación.
GRANT SELECT, INSERT ON ventas, detalle_ventas, compras, detalle_compras TO super_inter_app;
GRANT UPDATE (estado, fecha_anulacion, motivo_anulacion, id_usuario_anulacion)
    ON ventas TO super_inter_app;
GRANT USAGE ON SEQUENCE
    ventas_id_venta_seq,
    detalle_ventas_id_detalle_seq,
    compras_id_compra_seq,
    detalle_compras_id_detalle_seq
    TO super_inter_app;

-- Limpieza de datos de prueba (migración 006). Se restringe por la misma razón que la
-- función anterior.
REVOKE EXECUTE ON FUNCTION eliminar_datos_de_prueba() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION eliminar_datos_de_prueba() TO super_inter_app;

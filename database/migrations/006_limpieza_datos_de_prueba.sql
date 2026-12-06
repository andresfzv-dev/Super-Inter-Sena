-- =====================================================================
-- Migración 006 - Limpieza de los datos de prueba de ventas y compras
-- Motivo: las pruebas automáticas de la evidencia GA7-220501096-AA5-EV03
--         registran ventas y compras. La aplicación no tiene DELETE sobre
--         esas tablas y, mientras existan, las llaves foráneas impiden
--         borrar los usuarios, proveedores y productos de prueba.
-- Solución: una función SECURITY DEFINER, con el mismo patrón de la
--           migración 004, que borra todo en el orden que exigen las llaves
--           foráneas y al final llama a eliminar_usuarios_de_prueba().
-- =====================================================================

BEGIN;

CREATE FUNCTION eliminar_datos_de_prueba()
    RETURNS void
    LANGUAGE plpgsql
    SECURITY DEFINER
    -- search_path fijo por la misma razón de la migración 004: evita que quien llama haga
    -- que la función actúe, con los permisos del dueño, sobre tablas de otro esquema.
    SET search_path = public, pg_temp
AS $$
DECLARE
    -- Cabeceras que pierden alguna línea. Se guardan para borrar solo las que queden
    -- vacías por esta limpieza.
    ventas_afectadas  integer[];
    compras_afectadas integer[];
BEGIN
    -- Los filtros están fijos y no se reciben como parámetros, para que la función no
    -- pueda usarse con otros criterios.

    -- Líneas de ventas de usuarios de prueba o de productos de prueba.
    WITH eliminadas AS (
        DELETE FROM detalle_ventas d
        USING ventas v, usuarios u, productos p
        WHERE v.id_venta = d.id_venta
          AND u.id_usuario = v.id_usuario
          AND p.id_producto = d.id_producto
          AND (u.correo LIKE 'test-%' OR p.codigo LIKE 'TEST-%')
        RETURNING d.id_venta
    )
    SELECT array_agg(DISTINCT id_venta) INTO ventas_afectadas FROM eliminadas;

    -- Una venta real que además tenga un producto real conserva su cabecera y esa línea.
    DELETE FROM ventas v
    WHERE v.id_venta = ANY (ventas_afectadas)
      AND NOT EXISTS (SELECT 1 FROM detalle_ventas d WHERE d.id_venta = v.id_venta);

    -- Cabeceras de usuarios de prueba insertadas sin detalle por una prueba de repositorio.
    DELETE FROM ventas v
    USING usuarios u
    WHERE u.id_usuario = v.id_usuario
      AND u.correo LIKE 'test-%';

    -- Lo mismo para las compras, con los proveedores de prueba.
    WITH eliminadas AS (
        DELETE FROM detalle_compras d
        USING compras c, proveedores pr, productos p
        WHERE c.id_compra = d.id_compra
          AND pr.id_proveedor = c.id_proveedor
          AND p.id_producto = d.id_producto
          AND (pr.nombre LIKE 'TEST-%' OR p.codigo LIKE 'TEST-%')
        RETURNING d.id_compra
    )
    SELECT array_agg(DISTINCT id_compra) INTO compras_afectadas FROM eliminadas;

    DELETE FROM compras c
    WHERE c.id_compra = ANY (compras_afectadas)
      AND NOT EXISTS (SELECT 1 FROM detalle_compras d WHERE d.id_compra = c.id_compra);

    DELETE FROM compras c
    USING proveedores pr
    WHERE pr.id_proveedor = c.id_proveedor
      AND pr.nombre LIKE 'TEST-%';

    DELETE FROM productos WHERE codigo LIKE 'TEST-%';
    DELETE FROM proveedores WHERE nombre LIKE 'TEST-%';

    -- Si un usuario de prueba anuló una venta real, la llave foránea detiene la limpieza
    -- con un error. Es intencional: borrar al responsable dañaría el registro de RF-10.
    PERFORM eliminar_usuarios_de_prueba();
END;
$$;

COMMENT ON FUNCTION eliminar_datos_de_prueba() IS
    'Borra ventas, compras, productos, proveedores y usuarios de las pruebas (prefijos TEST- y test-). '
    'No ajusta el stock de productos reales. Solo la usan las pruebas; la aplicación no la llama.';

-- PostgreSQL otorga EXECUTE a PUBLIC por defecto en las funciones nuevas.
REVOKE EXECUTE ON FUNCTION eliminar_datos_de_prueba() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION eliminar_datos_de_prueba() TO super_inter_app;

COMMIT;

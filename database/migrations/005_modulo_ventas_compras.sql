-- =====================================================================
-- Migración 005 - Módulos de ventas y compras
-- Motivo: RF-07 (registrar ventas), RF-10 (anular y registrar las
--         anulaciones), RF-14 (recepción de mercancía), RF-17 y RNF-02
--         (gestión de roles), RF-25 (filtros) y decisiones de la evidencia
--         GA7-220501096-AA5-EV03:
--           * una venta no se borra: se anula y queda el registro
--           * índices para los filtros y para el historial de un producto
--           * permisos de la aplicación con el mínimo necesario
-- Requisito: ninguno sobre los datos (verificado antes de aplicar: ventas,
--            compras y usuarios con 0 filas)
-- =====================================================================

BEGIN;

-- ---------- ventas: estado y datos de la anulación ----------
ALTER TABLE ventas
    ADD COLUMN estado VARCHAR(20) NOT NULL DEFAULT 'REGISTRADA',
    ADD COLUMN fecha_anulacion TIMESTAMPTZ,
    ADD COLUMN motivo_anulacion VARCHAR(255),
    ADD COLUMN id_usuario_anulacion INTEGER;

ALTER TABLE ventas
    ADD CONSTRAINT chk_ventas_estado CHECK (estado IN ('REGISTRADA', 'ANULADA'));

ALTER TABLE ventas
    ADD CONSTRAINT fk_venta_usuario_anulacion
        FOREIGN KEY (id_usuario_anulacion) REFERENCES usuarios (id_usuario);

-- Los tres datos están completos si y solo si la venta está anulada. Así no puede
-- existir una anulación sin responsable o sin motivo, ni una venta vigente con datos
-- de anulación, aunque el cambio se haga por fuera de la aplicación.
ALTER TABLE ventas
    ADD CONSTRAINT chk_ventas_anulacion CHECK (
        (estado = 'ANULADA'
            AND fecha_anulacion IS NOT NULL
            AND motivo_anulacion IS NOT NULL
            AND id_usuario_anulacion IS NOT NULL)
        OR
        (estado = 'REGISTRADA'
            AND fecha_anulacion IS NULL
            AND motivo_anulacion IS NULL
            AND id_usuario_anulacion IS NULL)
    );

-- ---------- índices ----------
-- PostgreSQL no crea índices para las llaves foráneas. Los de fecha y proveedor atienden
-- los filtros de los listados; los de producto, el historial (RNF-06).
CREATE INDEX idx_ventas_fecha ON ventas (fecha);
CREATE INDEX idx_compras_fecha ON compras (fecha);
CREATE INDEX idx_compras_id_proveedor ON compras (id_proveedor);
CREATE INDEX idx_detalle_ventas_id_producto ON detalle_ventas (id_producto);
CREATE INDEX idx_detalle_compras_id_producto ON detalle_compras (id_producto);

-- ---------- permisos de la aplicación ----------
-- Sin DELETE en ninguna de las cuatro tablas: una venta se anula y una compra se conserva.
GRANT SELECT, INSERT ON ventas, detalle_ventas, compras, detalle_compras TO super_inter_app;

-- UPDATE limitado a las columnas de la anulación: la aplicación no puede cambiar la fecha
-- ni el usuario de una venta ya registrada.
GRANT UPDATE (estado, fecha_anulacion, motivo_anulacion, id_usuario_anulacion)
    ON ventas TO super_inter_app;

GRANT USAGE ON SEQUENCE
    ventas_id_venta_seq,
    detalle_ventas_id_detalle_seq,
    compras_id_compra_seq,
    detalle_compras_id_detalle_seq
    TO super_inter_app;

-- Gestión de usuarios (HU4): el administrador solo cambia el rol. La aplicación sigue sin
-- poder modificar el correo ni la contraseña de un usuario existente.
GRANT UPDATE (rol) ON usuarios TO super_inter_app;

COMMIT;

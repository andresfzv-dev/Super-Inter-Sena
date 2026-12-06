package com.superinter.venta.domain;

/**
 * Estado de una venta. Los valores coinciden con la restricción {@code chk_ventas_estado} de
 * la migración 005. Una venta nunca se borra: se anula y conserva su registro (RF-10).
 */
public enum EstadoVenta {
    REGISTRADA,
    ANULADA
}

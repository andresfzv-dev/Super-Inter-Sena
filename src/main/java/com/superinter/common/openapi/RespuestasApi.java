package com.superinter.common.openapi;

/**
 * Descripciones de las respuestas que se repiten en la documentación de los controladores,
 * para que el mismo código HTTP se explique igual en todos los módulos.
 */
public final class RespuestasApi {

    public static final String DATOS_INVALIDOS = "Datos inválidos; \"errores\" indica el motivo por campo";
    public static final String PARAMETRO_INVALIDO = "Un parámetro tiene un valor o un formato inválido";
    public static final String SIN_TOKEN = "Falta el token, no es válido o está vencido";
    public static final String SIN_PERMISO = "El rol del usuario no tiene permiso para esta operación";

    private RespuestasApi() {
    }
}

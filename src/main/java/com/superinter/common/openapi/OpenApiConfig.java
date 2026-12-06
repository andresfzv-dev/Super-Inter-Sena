package com.superinter.common.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación OpenAPI 3 de los servicios. Se consulta en {@code /swagger-ui.html} y la
 * especificación en {@code /v3/api-docs}.
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_SEGURIDAD = "bearerAuth";
    private static final String ESQUEMA_ERROR = "Error";

    private static final String DESCRIPCION = """
            API REST del sistema de gestión del supermercado Super Inter (SENA ADSO, evidencia \
            GA7-220501096-AA5-EV03).

            **RNF-01, autenticación:** todos los servicios exigen un token, excepto el registro \
            y el inicio de sesión.

            **RNF-02, permisos por rol:** cada operación indica los roles autorizados. Un rol \
            sin permiso recibe 403.

            **Cómo obtener el token**

            1. Registre un usuario con `POST /api/auth/registro` (queda con el rol CAJERO).
            2. Inicie sesión con `POST /api/auth/login` y copie el campo `token`.
            3. Use el botón **Authorize** y pegue solo el token, sin la palabra Bearer.

            El token guarda el rol que tenía el usuario al iniciar sesión. Si el administrador \
            cambia el rol, el usuario debe iniciar sesión de nuevo.
            """;

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Super Inter – API")
                        .version("7.0.0")
                        .description(DESCRIPCION)
                        .contact(new Contact()
                                .name("Andrés Felipe Zambrano Velasquez")
                                .url("https://github.com/andresfzv-dev/Super-Inter-Sena")))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_SEGURIDAD, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addSchemas(ESQUEMA_ERROR, esquemaError()))
                // Se exige en toda la API; las operaciones públicas lo anulan con
                // @SecurityRequirements sin valores. Así un endpoint nuevo se documenta
                // protegido, igual que en SeguridadConfig.
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_SEGURIDAD));
    }

    /**
     * Asigna el formato de error a todas las respuestas 4xx. Sin esto, springdoc las
     * documentaría con el cuerpo de la respuesta correcta, y habría que repetir el esquema
     * en cada {@code @ApiResponse}.
     */
    @Bean
    public OperationCustomizer respuestasDeErrorEnProblemDetail() {
        Content contenidoError = new Content().addMediaType("application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ESQUEMA_ERROR)));

        return (operacion, metodo) -> {
            operacion.getResponses().forEach((codigo, respuesta) -> {
                if (codigo.startsWith("4")) {
                    respuesta.setContent(contenidoError);
                }
            });
            return operacion;
        };
    }

    private Schema<?> esquemaError() {
        return new ObjectSchema()
                .description("Error en formato ProblemDetail (RFC 9457)")
                .addProperty("status", new IntegerSchema().description("Código HTTP").example(409))
                .addProperty("title", new StringSchema().description("Tipo de error")
                        .example("Conflicto con el estado actual"))
                .addProperty("detail", new StringSchema().description("Explicación del error")
                        .example("Ya existe un producto con el código 7701234567890"))
                .addProperty("instance", new StringSchema().description("Ruta de la petición")
                        .example("/api/productos"))
                .addProperty("errores", new ObjectSchema()
                        .description("Mensaje por campo. Solo aparece cuando el cuerpo no pasa las validaciones")
                        .additionalProperties(new StringSchema()));
    }
}

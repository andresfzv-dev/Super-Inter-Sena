package com.superinter.proveedor.dto;

import com.superinter.proveedor.domain.Proveedor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representación de un proveedor en las vistas JSP y en las respuestas de la API.
 */
@Schema(description = "Proveedor")
public record ProveedorResponse(
        @Schema(description = "Id del proveedor", example = "1")
        Integer idProveedor,
        @Schema(description = "Nombre o razón social; no se repite", example = "Distribuidora Andina")
        String nombre,
        @Schema(description = "Persona de contacto; opcional", example = "María Peña")
        String contacto,
        @Schema(description = "Teléfono; opcional", example = "+57 604 555 0101")
        String telefono,
        @Schema(description = "Correo; opcional", example = "pedidos@andina.com")
        String correo) {

    public static ProveedorResponse desde(Proveedor proveedor) {
        return new ProveedorResponse(
                proveedor.getIdProveedor(),
                proveedor.getNombre(),
                proveedor.getContacto(),
                proveedor.getTelefono(),
                proveedor.getCorreo());
    }
}
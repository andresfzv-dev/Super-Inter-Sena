package com.superinter.common.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Objects;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Rechaza una lista con el mismo producto en más de una línea.
 *
 * <p>Se rechaza en lugar de agrupar porque una línea repetida suele ser un error de
 * digitación, y sumarla en silencio vendería o ingresaría el doble. En una compra, además,
 * las dos líneas pueden traer costos distintos y no habría un precio único que guardar.
 */
@Documented
@Constraint(validatedBy = ProductosSinRepetir.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ProductosSinRepetir {

    String message() default "Un producto no puede aparecer en más de una línea";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<ProductosSinRepetir, List<? extends LineaDeProducto>> {

        /** Las líneas o ids nulos los reportan sus propias validaciones; aquí se omiten. */
        @Override
        public boolean isValid(List<? extends LineaDeProducto> lineas, ConstraintValidatorContext contexto) {
            if (lineas == null) {
                return true;
            }
            List<Integer> ids = lineas.stream()
                    .filter(Objects::nonNull)
                    .map(LineaDeProducto::idProducto)
                    .filter(Objects::nonNull)
                    .toList();
            return ids.stream().distinct().count() == ids.size();
        }
    }
}

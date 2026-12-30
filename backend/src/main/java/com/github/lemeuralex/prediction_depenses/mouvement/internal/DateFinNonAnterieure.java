package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** La date de fin est postérieure ou égale à la date du mouvement. */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateFinNonAnterieureValidator.class)
public @interface DateFinNonAnterieure {

    String message() default "la date de fin ne doit pas être antérieure à la date du mouvement";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

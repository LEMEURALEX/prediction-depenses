package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Seul un mouvement fixe peut avoir une date de fin. */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateFinReserveeAuFixeValidator.class)
public @interface DateFinReserveeAuFixe {

    String message() default "seul un mouvement fixe peut avoir une date de fin";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

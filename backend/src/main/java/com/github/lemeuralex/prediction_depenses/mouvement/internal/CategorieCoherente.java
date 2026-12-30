package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Une dépense doit avoir une catégorie, une entrée ne doit pas en avoir. */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CategorieCoherenteValidator.class)
public @interface CategorieCoherente {

    String message() default "une dépense doit avoir une catégorie, une entrée ne doit pas en avoir";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

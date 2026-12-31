package com.github.lemeuralex.prediction_depenses.commun;

import com.github.lemeuralex.prediction_depenses.commun.internal.DateValideValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** La date appartient à un mois accepté par {@link MoisValide}. Une date absente est acceptée. */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateValideValidator.class)
public @interface DateValide {

    String message() default "la date doit être comprise entre le 01/01/2000 et le 31/12/2100";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

package com.github.lemeuralex.prediction_depenses.commun;

import com.github.lemeuralex.prediction_depenses.commun.internal.MoisValideValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Le mois est compris entre 2000-01 et 2100-12 inclus. Un mois absent est accepté. */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MoisValideValidator.class)
public @interface MoisValide {

    String message() default "le mois doit être compris entre 2000-01 et 2100-12";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Taille maximale d'un texte en octets UTF-8 : un caractère accentué en occupe plusieurs. */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = OctetsMaxValidator.class)
public @interface OctetsMax {

    int value();

    String message() default "le texte ne doit pas dépasser {value} octets en UTF-8";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;
import org.jspecify.annotations.Nullable;

public class OctetsMaxValidator implements ConstraintValidator<OctetsMax, String> {

    private int maximum;

    @Override
    public void initialize(OctetsMax contrainte) {
        maximum = contrainte.value();
    }

    @Override
    public boolean isValid(@Nullable String texte, ConstraintValidatorContext context) {
        // Texte absent : du ressort de @NotBlank
        return texte == null || texte.getBytes(StandardCharsets.UTF_8).length <= maximum;
    }
}

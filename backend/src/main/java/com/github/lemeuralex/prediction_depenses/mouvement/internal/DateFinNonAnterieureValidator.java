package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jspecify.annotations.Nullable;

public class DateFinNonAnterieureValidator implements ConstraintValidator<DateFinNonAnterieure, MouvementRequest> {

    @Override
    public boolean isValid(@Nullable MouvementRequest request, ConstraintValidatorContext context) {
        // Date du mouvement absente : déjà signalée par @NotNull
        if (request == null || request.dateFin() == null || request.dateMouvement() == null) {
            return true;
        }
        if (!request.dateFin().isBefore(request.dateMouvement())) {
            return true;
        }

        // Rattache l'erreur au champ dateFin plutôt qu'à l'objet entier
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("dateFin")
                .addConstraintViolation();
        return false;
    }
}

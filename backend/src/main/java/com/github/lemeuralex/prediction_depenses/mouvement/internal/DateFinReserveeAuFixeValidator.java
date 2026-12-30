package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jspecify.annotations.Nullable;

public class DateFinReserveeAuFixeValidator implements ConstraintValidator<DateFinReserveeAuFixe, MouvementRequest> {

    @Override
    public boolean isValid(@Nullable MouvementRequest request, ConstraintValidatorContext context) {
        // Récurrence absente : déjà signalée par @NotNull
        if (request == null || request.dateFin() == null || request.recurrence() == null) {
            return true;
        }
        if (request.recurrence() == Recurrence.FIXE) {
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

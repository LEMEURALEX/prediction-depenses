package com.github.lemeuralex.prediction_depenses.mouvement;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DateFinReserveeAuFixeValidator implements ConstraintValidator<DateFinReserveeAuFixe, MouvementRequest> {

    @Override
    public boolean isValid(MouvementRequest request, ConstraintValidatorContext context) {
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

package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CategorieCoherenteValidator implements ConstraintValidator<CategorieCoherente, MouvementRequest> {

    @Override
    public boolean isValid(MouvementRequest request, ConstraintValidatorContext context) {
        // Sens absent : déjà signalé par @NotNull
        if (request == null || request.sens() == null) {
            return true;
        }
        if ((request.sens() == Sens.DEPENSE) == (request.categorie() != null)) {
            return true;
        }

        // Rattache l'erreur au champ categorie plutôt qu'à l'objet entier
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("categorie")
                .addConstraintViolation();
        return false;
    }
}

package com.github.lemeuralex.prediction_depenses.commun.internal;

import com.github.lemeuralex.prediction_depenses.commun.MoisValide;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.YearMonth;
import org.jspecify.annotations.Nullable;

public class MoisValideValidator implements ConstraintValidator<MoisValide, YearMonth> {

    private static final YearMonth PREMIER_MOIS = YearMonth.of(2000, 1);
    private static final YearMonth DERNIER_MOIS = YearMonth.of(2100, 12);

    @Override
    public boolean isValid(@Nullable YearMonth mois, ConstraintValidatorContext context) {
        // Mois absent : du ressort de @NotNull ou du caractère obligatoire du paramètre
        return mois == null || estDansPlage(mois);
    }

    static boolean estDansPlage(YearMonth mois) {
        return !mois.isBefore(PREMIER_MOIS) && !mois.isAfter(DERNIER_MOIS);
    }
}

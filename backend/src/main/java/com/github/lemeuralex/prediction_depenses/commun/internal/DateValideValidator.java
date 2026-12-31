package com.github.lemeuralex.prediction_depenses.commun.internal;

import com.github.lemeuralex.prediction_depenses.commun.DateValide;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import java.time.YearMonth;
import org.jspecify.annotations.Nullable;

public class DateValideValidator implements ConstraintValidator<DateValide, LocalDate> {

    @Override
    public boolean isValid(@Nullable LocalDate date, ConstraintValidatorContext context) {
        // Date absente : du ressort de @NotNull
        return date == null || MoisValideValidator.estDansPlage(YearMonth.from(date));
    }
}

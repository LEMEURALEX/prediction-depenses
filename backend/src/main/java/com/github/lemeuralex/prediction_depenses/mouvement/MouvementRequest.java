package com.github.lemeuralex.prediction_depenses.mouvement;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MouvementRequest(
        @NotBlank @Size(max = 255) String libelle,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal montant,
        @NotNull Sens sens,
        @NotNull Recurrence recurrence,
        Categorie categorie,
        @NotNull LocalDate dateMouvement) {

    @AssertTrue(message = "une dépense doit avoir une catégorie, une entrée ne doit pas en avoir")
    public boolean isCategorieCoherente() {
        // Sens absent : déjà signalé par @NotNull
        if (sens == null) {
            return true;
        }
        return (sens == Sens.DEPENSE) == (categorie != null);
    }

}

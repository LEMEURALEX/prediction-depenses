package com.github.lemeuralex.prediction_depenses.mouvement;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.CategorieCoherente;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.DateFinNonAnterieure;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.DateFinReserveeAuFixe;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@CategorieCoherente
@DateFinReserveeAuFixe
@DateFinNonAnterieure
public record MouvementRequest(
        @NotBlank @Size(max = 255) String libelle,

        @NotNull @Positive @Digits(integer = 10, fraction = 2)
        BigDecimal montant,

        @NotNull Sens sens,
        @NotNull Recurrence recurrence,
        Categorie categorie,
        @NotNull LocalDate dateMouvement,
        LocalDate dateFin) {}

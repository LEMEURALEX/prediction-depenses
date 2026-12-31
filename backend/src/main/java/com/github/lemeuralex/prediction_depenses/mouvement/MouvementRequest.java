package com.github.lemeuralex.prediction_depenses.mouvement;

import com.github.lemeuralex.prediction_depenses.commun.DateValide;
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
import org.jspecify.annotations.Nullable;

@CategorieCoherente
@DateFinReserveeAuFixe
@DateFinNonAnterieure
public record MouvementRequest(
        @NotBlank(message = "le libellé est obligatoire")
        @Size(max = 255, message = "le libellé ne doit pas dépasser {max} caractères")
        String libelle,

        @NotNull(message = "le montant est obligatoire")
        @Positive(message = "le montant doit être supérieur à 0")
        @Digits(
                integer = 10,
                fraction = 2,
                message = "le montant doit avoir au plus {integer} chiffres avant la virgule et {fraction} après")
        BigDecimal montant,

        @NotNull(message = "le sens est obligatoire") Sens sens,
        @NotNull(message = "la récurrence est obligatoire") Recurrence recurrence,
        @Nullable Categorie categorie,

        @NotNull(message = "la date du mouvement est obligatoire") @DateValide
        LocalDate dateMouvement,

        @Nullable @DateValide LocalDate dateFin) {}

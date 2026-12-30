package com.github.lemeuralex.prediction_depenses.mouvement;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

public record MouvementResponse(
        @Nullable Long id,
        String libelle,
        BigDecimal montant,
        Sens sens,
        Recurrence recurrence,
        @Nullable Categorie categorie,
        LocalDate dateMouvement,
        @Nullable LocalDate dateFin) {

    static MouvementResponse from(Mouvement mouvement) {
        return new MouvementResponse(
                mouvement.getId(),
                mouvement.getLibelle(),
                mouvement.getMontant(),
                mouvement.getSens(),
                mouvement.getRecurrence(),
                mouvement.getCategorie(),
                mouvement.getDateMouvement(),
                mouvement.getDateFin());
    }
}

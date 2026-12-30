package com.github.lemeuralex.prediction_depenses.mouvement;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;

public record MouvementResponse(Long id, String libelle, BigDecimal montant, Sens sens, Recurrence recurrence, Categorie categorie, LocalDate dateMouvement, LocalDate dateFin) {

    static MouvementResponse from(Mouvement mouvement) {
        return new MouvementResponse(
                mouvement.getId(),
                mouvement.getLibelle(),
                mouvement.getMontant(),
                mouvement.getSens(),
                mouvement.getRecurrence(),
                mouvement.getCategorie(),
                mouvement.getDateMouvement(),
                mouvement.getDateFin()
        );
    }
}

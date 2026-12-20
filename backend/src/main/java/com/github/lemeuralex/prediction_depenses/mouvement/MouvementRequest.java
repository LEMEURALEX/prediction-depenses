package com.github.lemeuralex.prediction_depenses.mouvement;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MouvementRequest(String libelle, BigDecimal montant, Sens sens, Recurrence recurrence, Categorie categorie, LocalDate dateMouvement) {

}

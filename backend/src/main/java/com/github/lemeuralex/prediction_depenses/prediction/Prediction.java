package com.github.lemeuralex.prediction_depenses.prediction;

import java.util.List;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;

/**
 * Prévision d'un mois.
 *
 * @param budget   budget calculé sur les mouvements prévus : {@code reel} y contient donc des montants prévus
 * @param tendance une ligne par catégorie de dépense, dans l'ordre de l'énumération
 */
public record Prediction(BudgetMensuel budget, List<Tendance> tendance) {
}

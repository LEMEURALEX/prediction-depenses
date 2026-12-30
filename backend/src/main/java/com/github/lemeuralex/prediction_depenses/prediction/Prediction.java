package com.github.lemeuralex.prediction_depenses.prediction;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import java.util.List;

/**
 * Prévision d'un mois.
 *
 * @param budget   budget calculé sur les mouvements prévus : {@code reel} y contient donc des montants prévus
 * @param tendance une ligne par catégorie de dépense, dans l'ordre de l'énumération
 */
public record Prediction(BudgetMensuel budget, List<Tendance> tendance) {}

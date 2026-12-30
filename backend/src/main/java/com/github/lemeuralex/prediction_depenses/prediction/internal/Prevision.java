package com.github.lemeuralex.prediction_depenses.prediction.internal;

import java.util.List;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.prediction.Tendance;

/** Résultat de {@link CalculPrediction}, avant le calcul du budget. */
public record Prevision(List<MouvementResponse> mouvementsPrevus, List<Tendance> tendance) {
}

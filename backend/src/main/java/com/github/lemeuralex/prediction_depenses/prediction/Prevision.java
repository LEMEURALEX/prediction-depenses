package com.github.lemeuralex.prediction_depenses.prediction;

import java.util.List;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;

/** Résultat de {@link CalculPrediction}, avant le calcul du budget. */
record Prevision(List<MouvementResponse> mouvementsPrevus, List<Tendance> tendance) {
}

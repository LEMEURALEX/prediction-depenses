package com.github.lemeuralex.prediction_depenses.prediction;

import java.util.List;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;

/** @param moyennes moyennes glissantes des mouvements ponctuels, de la plus ancienne à la plus récente */
public record Tendance(Sens sens, Categorie categorie, List<MoyenneGlissante> moyennes) {
}

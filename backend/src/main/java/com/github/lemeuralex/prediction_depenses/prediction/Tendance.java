package com.github.lemeuralex.prediction_depenses.prediction;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.util.List;

/** @param moyennes moyennes glissantes des mouvements ponctuels, de la plus ancienne à la plus récente */
public record Tendance(Sens sens, Categorie categorie, List<MoyenneGlissante> moyennes) {}

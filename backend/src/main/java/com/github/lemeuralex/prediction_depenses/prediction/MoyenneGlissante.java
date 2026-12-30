package com.github.lemeuralex.prediction_depenses.prediction;

import java.math.BigDecimal;
import java.time.YearMonth;

/** @param dernierMois dernier mois de la fenêtre, inclus dans la moyenne */
public record MoyenneGlissante(YearMonth dernierMois, BigDecimal montant) {}

package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculs du budget selon la règle 50/30/20 : fonctions pures, sans Spring ni accès aux données. */
final class CalculBudget {

    private CalculBudget() {
    }

    static Repartition calculateRepartition(BigDecimal revenus) {
        BigDecimal total = revenus.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal besoin = total.multiply(new BigDecimal("0.5")).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal envie = total.multiply(new BigDecimal("0.3")).setScale(2, RoundingMode.HALF_EVEN);
        // l'épargne absorbe les écarts d'arrondi : besoin + envie + epargne == total
        BigDecimal epargne = total.subtract(besoin).subtract(envie);
        return new Repartition(besoin, envie, epargne);
    }
}

package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Budget d'un mois comparé à la règle 50/30/20.
 *
 * @param ecart cible − réel : positif = marge restante, négatif = dépassement
 * @param reste revenus − total des dépenses
 */
public record BudgetMensuel(
        YearMonth mois,
        BigDecimal revenus,
        Repartition cible,
        Repartition reel,
        Repartition ecart,
        BigDecimal reste) {
}

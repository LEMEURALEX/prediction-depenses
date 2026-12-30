package com.github.lemeuralex.prediction_depenses.budget.internal;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.Repartition;
import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Predicate;

/** Calculs du budget selon la règle 50/30/20 : fonctions pures, sans Spring ni accès aux données. */
public final class CalculBudget {

    private CalculBudget() {}

    /** @param mouvements mouvements du mois, déjà filtrés */
    public static BudgetMensuel calculateBudgetMensuel(YearMonth mois, List<MouvementResponse> mouvements) {
        BigDecimal revenus = sum(mouvements, mouvement -> mouvement.sens() == Sens.ENTREE);
        Repartition cible = calculateRepartition(revenus);
        Repartition reel = new Repartition(
                sumDepenses(mouvements, Categorie.BESOIN),
                sumDepenses(mouvements, Categorie.ENVIE),
                sumDepenses(mouvements, Categorie.EPARGNE));

        return new BudgetMensuel(mois, revenus, cible, reel, cible.subtract(reel), revenus.subtract(reel.total()));
    }

    static Repartition calculateRepartition(BigDecimal revenus) {
        BigDecimal total = revenus.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal besoin = total.multiply(new BigDecimal("0.5")).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal envie = total.multiply(new BigDecimal("0.3")).setScale(2, RoundingMode.HALF_EVEN);
        // l'épargne absorbe les écarts d'arrondi : besoin + envie + epargne == total
        BigDecimal epargne = total.subtract(besoin).subtract(envie);
        return new Repartition(besoin, envie, epargne);
    }

    private static BigDecimal sumDepenses(List<MouvementResponse> mouvements, Categorie categorie) {
        return sum(mouvements, mouvement -> mouvement.sens() == Sens.DEPENSE && mouvement.categorie() == categorie);
    }

    private static BigDecimal sum(List<MouvementResponse> mouvements, Predicate<MouvementResponse> filtre) {
        return mouvements.stream()
                .filter(filtre)
                .map(MouvementResponse::montant)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_EVEN);
    }
}

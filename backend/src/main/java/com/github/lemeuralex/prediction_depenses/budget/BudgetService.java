package com.github.lemeuralex.prediction_depenses.budget;

import java.time.YearMonth;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.lemeuralex.prediction_depenses.budget.internal.CalculBudget;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final MouvementService mouvementService;

    @Transactional(readOnly = true)
    public BudgetMensuel getBudgetMensuel(YearMonth mois) {
        return calculateBudgetMensuel(mois, mouvementService.findMouvementsByMois(mois));
    }

    /** Budgets de {@code nombreMois} mois, du plus ancien au plus récent, {@code jusqua} inclus. */
    @Transactional(readOnly = true)
    public List<BudgetMensuel> getHistorique(YearMonth jusqua, int nombreMois) {
        return Stream.iterate(jusqua.minusMonths(nombreMois - 1L), mois -> mois.plusMonths(1))
                .limit(nombreMois)
                .map(this::getBudgetMensuel)
                .toList();
    }

    /**
     * Calcule un budget sur les mouvements fournis, sans accès aux données.
     *
     * @param mouvements mouvements du mois, déjà filtrés
     */
    public BudgetMensuel calculateBudgetMensuel(YearMonth mois, List<MouvementResponse> mouvements) {
        return CalculBudget.calculateBudgetMensuel(mois, mouvements);
    }
}

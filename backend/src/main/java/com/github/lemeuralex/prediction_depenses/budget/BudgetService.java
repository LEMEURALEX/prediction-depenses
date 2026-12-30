package com.github.lemeuralex.prediction_depenses.budget;

import java.time.YearMonth;
import java.util.List;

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

    /**
     * Calcule un budget sur les mouvements fournis, sans accès aux données.
     *
     * @param mouvements mouvements du mois, déjà filtrés
     */
    public BudgetMensuel calculateBudgetMensuel(YearMonth mois, List<MouvementResponse> mouvements) {
        return CalculBudget.calculateBudgetMensuel(mois, mouvements);
    }
}

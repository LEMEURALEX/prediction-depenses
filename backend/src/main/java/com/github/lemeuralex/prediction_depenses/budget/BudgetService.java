package com.github.lemeuralex.prediction_depenses.budget;

import java.time.YearMonth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final MouvementService mouvementService;

    @Transactional(readOnly = true)
    public BudgetMensuel getBudgetMensuel(YearMonth mois) {
        return CalculBudget.calculateBudgetMensuel(mois, mouvementService.findMouvementsByMois(mois));
    }
}

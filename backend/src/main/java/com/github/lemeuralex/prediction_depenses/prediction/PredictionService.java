package com.github.lemeuralex.prediction_depenses.prediction;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.BudgetService;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.prediction.internal.CalculPrediction;
import com.github.lemeuralex.prediction_depenses.prediction.internal.Prevision;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final MouvementService mouvementService;
    private final BudgetService budgetService;

    @Transactional(readOnly = true)
    public Prediction getPrediction(YearMonth mois) {
        Map<YearMonth, List<MouvementResponse>> mouvementsParMois = Stream.concat(
                        CalculPrediction.getMoisHistorique(mois).stream(), Stream.of(mois))
                .collect(Collectors.toMap(m -> m, mouvementService::findMouvementsByMois));

        Prevision prevision = CalculPrediction.calculatePrevision(mois, mouvementsParMois);
        BudgetMensuel budget = budgetService.calculateBudgetMensuel(mois, prevision.mouvementsPrevus());
        return new Prediction(budget, prevision.tendance());
    }
}

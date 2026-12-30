package com.github.lemeuralex.prediction_depenses.prediction;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final MouvementService mouvementService;

    @Transactional(readOnly = true)
    public Prediction getPrediction(YearMonth mois) {
        // Mois d'historique, puis le mois prédit
        Map<YearMonth, List<MouvementResponse>> mouvementsParMois = Stream
                .iterate(mois.minusMonths(CalculPrediction.MOIS_HISTORIQUE), m -> m.plusMonths(1))
                .limit(CalculPrediction.MOIS_HISTORIQUE + 1L)
                .collect(Collectors.toMap(m -> m, mouvementService::findMouvementsByMois));

        return CalculPrediction.calculatePrediction(mois, mouvementsParMois);
    }
}

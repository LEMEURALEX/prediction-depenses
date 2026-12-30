package com.github.lemeuralex.prediction_depenses.prediction.internal;

import java.time.YearMonth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.github.lemeuralex.prediction_depenses.commun.MoisValide;
import com.github.lemeuralex.prediction_depenses.prediction.Prediction;
import com.github.lemeuralex.prediction_depenses.prediction.PredictionService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/prediction")
@RequiredArgsConstructor
class PredictionController {

    private final PredictionService predictionService;

    @GetMapping("/{mois}")
    public ResponseEntity<Prediction> getPrediction(@PathVariable @MoisValide YearMonth mois) {
        return ResponseEntity.ok(predictionService.getPrediction(mois));
    }
}

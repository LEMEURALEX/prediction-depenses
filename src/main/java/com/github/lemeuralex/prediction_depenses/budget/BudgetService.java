package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BudgetService {

    public Repartition getRepartition(BigDecimal revenu) {
        BigDecimal besoin = revenu.multiply(BigDecimal.valueOf(0.5)).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal envie = revenu.multiply(BigDecimal.valueOf(0.3)).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal epargne = revenu.multiply(BigDecimal.valueOf(0.2)).setScale(2, RoundingMode.HALF_EVEN);
        return new Repartition(besoin, envie, epargne);
    }
    
}

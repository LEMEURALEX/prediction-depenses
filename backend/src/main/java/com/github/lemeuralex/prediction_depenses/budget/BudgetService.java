package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;

@Service
public class BudgetService {

    public Repartition getRepartition(BigDecimal revenu) {
        BigDecimal total = revenu.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal besoin = total.multiply(BigDecimal.valueOf(0.5)).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal envie = total.multiply(BigDecimal.valueOf(0.3)).setScale(2, RoundingMode.HALF_EVEN);
        // l'épargne absorbe les écarts d'arrondi : besoin + envie + epargne == total
        BigDecimal epargne = total.subtract(besoin).subtract(envie);
        return new Repartition(besoin, envie, epargne);
    }
    
}

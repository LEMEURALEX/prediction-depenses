package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;

public record Repartition(BigDecimal besoin, BigDecimal envie, BigDecimal epargne) {

    Repartition subtract(Repartition autre) {
        return new Repartition(
                besoin.subtract(autre.besoin),
                envie.subtract(autre.envie),
                epargne.subtract(autre.epargne));
    }

    BigDecimal total() {
        return besoin.add(envie).add(epargne);
    }
}

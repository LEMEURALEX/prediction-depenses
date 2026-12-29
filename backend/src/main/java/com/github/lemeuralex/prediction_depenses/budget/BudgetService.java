package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

@Service
public class BudgetService {

    public Repartition getRepartition(BigDecimal revenu) {
        return CalculBudget.calculateRepartition(revenu);
    }
}

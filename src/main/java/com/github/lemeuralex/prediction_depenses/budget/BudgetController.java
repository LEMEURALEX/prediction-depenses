package com.github.lemeuralex.prediction_depenses.budget;

import java.math.BigDecimal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/budget")
@RequiredArgsConstructor
public class BudgetController {
    
    private final BudgetService budgetService;

    @GetMapping("/repartition/{revenu}")
    public Repartition getRepartition(@PathVariable BigDecimal revenu) {
        return budgetService.getRepartition(revenu);
    }
}

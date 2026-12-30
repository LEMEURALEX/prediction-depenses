package com.github.lemeuralex.prediction_depenses.budget.internal;

import java.time.YearMonth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.BudgetService;
import com.github.lemeuralex.prediction_depenses.commun.MoisValide;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/budget")
@RequiredArgsConstructor
class BudgetController {

    private final BudgetService budgetService;

    @GetMapping("/{mois}")
    public ResponseEntity<BudgetMensuel> getBudgetMensuel(@PathVariable @MoisValide YearMonth mois) {
        return ResponseEntity.ok(budgetService.getBudgetMensuel(mois));
    }
}

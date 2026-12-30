package com.github.lemeuralex.prediction_depenses.budget.internal;

import java.time.YearMonth;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.BudgetService;
import com.github.lemeuralex.prediction_depenses.commun.MoisValide;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

    @GetMapping("/historique")
    public ResponseEntity<List<BudgetMensuel>> getHistorique(
            @RequestParam @MoisValide YearMonth jusqua,
            @RequestParam(defaultValue = "6") @Min(1) @Max(24) int nombreMois) {
        return ResponseEntity.ok(budgetService.getHistorique(jusqua, nombreMois));
    }
}

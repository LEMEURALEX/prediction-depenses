package com.github.lemeuralex.prediction_depenses.budget;

import java.time.YearMonth;

import org.springframework.http.ResponseEntity;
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

    @GetMapping("/{mois}")
    public ResponseEntity<BudgetMensuel> getBudgetMensuel(@PathVariable YearMonth mois) {
        return ResponseEntity.ok(budgetService.getBudgetMensuel(mois));
    }
}

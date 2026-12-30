package com.github.lemeuralex.prediction_depenses.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Le calcul lui-même est testé dans {@code CalculBudgetTest}. */
class BudgetServiceTest {

    private final MouvementService mouvementService = mock(MouvementService.class);
    private final BudgetService service = new BudgetService(mouvementService);

    @Nested
    class Accepte {

        @Test
        void mouvements_du_mois_demande() {
            YearMonth mois = YearMonth.of(2026, 12);
            given(mouvementService.findMouvementsByMois(mois)).willReturn(List.of(salaire()));

            BudgetMensuel budget = service.getBudgetMensuel(mois);

            assertThat(budget.mois()).isEqualTo(mois);
            assertThat(budget.revenus()).isEqualTo(new BigDecimal("2000.00"));
        }

        @Test
        void mouvements_fournis() {
            YearMonth mois = YearMonth.of(2027, 1);

            BudgetMensuel budget = service.calculateBudgetMensuel(mois, List.of(salaire()));

            assertThat(budget.mois()).isEqualTo(mois);
            assertThat(budget.revenus()).isEqualTo(new BigDecimal("2000.00"));
            verifyNoInteractions(mouvementService);
        }

        @Test
        void historique_sur_trois_mois() {
            given(mouvementService.findMouvementsByMois(YearMonth.of(2026, 10)))
                    .willReturn(List.of(salaire("1000.00")));
            given(mouvementService.findMouvementsByMois(YearMonth.of(2026, 11)))
                    .willReturn(List.of(salaire("1100.00")));
            given(mouvementService.findMouvementsByMois(YearMonth.of(2026, 12)))
                    .willReturn(List.of(salaire("1200.00")));

            List<BudgetMensuel> historique = service.getHistorique(YearMonth.of(2026, 12), 3);

            assertThat(historique)
                    .extracting(BudgetMensuel::mois, BudgetMensuel::revenus)
                    .containsExactly(
                            tuple(YearMonth.of(2026, 10), new BigDecimal("1000.00")),
                            tuple(YearMonth.of(2026, 11), new BigDecimal("1100.00")),
                            tuple(YearMonth.of(2026, 12), new BigDecimal("1200.00")));
        }

        @Test
        void historique_d_un_mois() {
            List<BudgetMensuel> historique = service.getHistorique(YearMonth.of(2026, 12), 1);

            assertThat(historique).extracting(BudgetMensuel::mois).containsExactly(YearMonth.of(2026, 12));
        }

        @Test
        void historique_a_cheval_sur_deux_annees() {
            List<BudgetMensuel> historique = service.getHistorique(YearMonth.of(2027, 1), 3);

            assertThat(historique)
                    .extracting(BudgetMensuel::mois)
                    .containsExactly(YearMonth.of(2026, 11), YearMonth.of(2026, 12), YearMonth.of(2027, 1));
        }
    }

    private static MouvementResponse salaire() {
        return salaire("2000.00");
    }

    private static MouvementResponse salaire(String montant) {
        return new MouvementResponse(
                1L,
                "Salaire",
                new BigDecimal(montant),
                Sens.ENTREE,
                Recurrence.FIXE,
                null,
                LocalDate.of(2026, 1, 1),
                null);
    }
}

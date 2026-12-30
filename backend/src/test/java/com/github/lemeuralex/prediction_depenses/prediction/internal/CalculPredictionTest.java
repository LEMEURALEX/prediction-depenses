package com.github.lemeuralex.prediction_depenses.prediction.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import com.github.lemeuralex.prediction_depenses.prediction.MoyenneGlissante;
import com.github.lemeuralex.prediction_depenses.prediction.Tendance;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CalculPredictionTest {

    private static final YearMonth JUIN = YearMonth.of(2026, 6);
    private static final YearMonth JUILLET = YearMonth.of(2026, 7);
    private static final YearMonth AOUT = YearMonth.of(2026, 8);
    private static final YearMonth SEPTEMBRE = YearMonth.of(2026, 9);
    private static final YearMonth OCTOBRE = YearMonth.of(2026, 10);
    private static final YearMonth NOVEMBRE = YearMonth.of(2026, 11);
    private static final YearMonth DECEMBRE = YearMonth.of(2026, 12);
    /** Mois prédit. */
    private static final YearMonth JANVIER = YearMonth.of(2027, 1);

    @Nested
    class Accepte {

        @Test
        void fixes_sans_ponctuel() {
            Prevision prevision = calculate(Map.of(JANVIER, List.of(salaire("2000"), fixe("650", Categorie.BESOIN))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            salaire("2000"),
                            fixe("650", Categorie.BESOIN),
                            prevu("0.00", Categorie.BESOIN),
                            prevu("0.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
            assertThat(prevision.tendance())
                    .containsExactly(
                            tendance(Categorie.BESOIN, "0.00", "0.00", "0.00", "0.00"),
                            tendance(Categorie.ENVIE, "0.00", "0.00", "0.00", "0.00"),
                            tendance(Categorie.EPARGNE, "0.00", "0.00", "0.00", "0.00"));
        }

        @Test
        void restaurants_90_60_30() {
            Prevision prevision = calculate(Map.of(
                    OCTOBRE, List.of(ponctuel("90", Categorie.ENVIE)),
                    NOVEMBRE, List.of(ponctuel("60", Categorie.ENVIE)),
                    DECEMBRE, List.of(ponctuel("30", Categorie.ENVIE))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            prevu("0.00", Categorie.BESOIN),
                            prevu("60.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
        }

        @Test
        void ponctuel_100_sur_mois_unique() {
            Prevision prevision = calculate(Map.of(NOVEMBRE, List.of(ponctuel("100", Categorie.BESOIN))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            prevu("33.33", Categorie.BESOIN),
                            prevu("0.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
        }

        @Test
        void fixe_termine_avant_mois() {
            MouvementResponse termine = new MouvementResponse(
                    1L,
                    "Abonnement",
                    new BigDecimal("50"),
                    Sens.DEPENSE,
                    Recurrence.FIXE,
                    Categorie.ENVIE,
                    LocalDate.of(2026, 1, 1),
                    LocalDate.of(2026, 12, 31));

            // Absent de janvier : exclu par la recherche par mois, testée dans MouvementsDuMoisTest
            Prevision prevision = calculate(Map.of(
                    DECEMBRE, List.of(termine, fixe("650", Categorie.BESOIN)),
                    JANVIER, List.of(fixe("650", Categorie.BESOIN))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            fixe("650", Categorie.BESOIN),
                            prevu("0.00", Categorie.BESOIN),
                            prevu("0.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
        }

        @Test
        void prime_ponctuelle_sur_trois_mois_precedents() {
            MouvementResponse prime = mouvement("300", Sens.ENTREE, Recurrence.PONCTUEL, null);

            Prevision prevision = calculate(Map.of(
                    OCTOBRE, List.of(prime),
                    NOVEMBRE, List.of(prime),
                    DECEMBRE, List.of(prime),
                    JANVIER, List.of(salaire("2000"))));

            assertThat(prevision).isEqualTo(calculate(Map.of(JANVIER, List.of(salaire("2000")))));
            assertThat(prevision.mouvementsPrevus())
                    .filteredOn(mouvement -> mouvement.sens() == Sens.ENTREE)
                    .containsExactly(salaire("2000"));
        }

        @Test
        void ponctuel_mois_predit_ignore() {
            Prevision prevision = calculate(
                    Map.of(JANVIER, List.of(fixe("650", Categorie.BESOIN), ponctuel("80", Categorie.BESOIN))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            fixe("650", Categorie.BESOIN),
                            prevu("0.00", Categorie.BESOIN),
                            prevu("0.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
        }

        @Test
        void ponctuel_quatre_mois_avant() {
            Prevision prevision = calculate(Map.of(SEPTEMBRE, List.of(ponctuel("90", Categorie.ENVIE))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            prevu("0.00", Categorie.BESOIN),
                            prevu("0.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
            assertThat(prevision.tendance()).contains(tendance(Categorie.ENVIE, "30.00", "30.00", "30.00", "0.00"));
        }

        @Test
        void ponctuel_sept_mois_avant() {
            Prevision prevision = calculate(Map.of(JUIN, List.of(ponctuel("90", Categorie.ENVIE))));

            assertThat(prevision).isEqualTo(calculate(Map.of()));
        }

        @Test
        void tendance_six_mois() {
            Prevision prevision = calculate(Map.of(
                    JUILLET, List.of(ponctuel("10", Categorie.ENVIE)),
                    AOUT, List.of(ponctuel("20", Categorie.ENVIE)),
                    SEPTEMBRE, List.of(ponctuel("60", Categorie.ENVIE)),
                    OCTOBRE, List.of(ponctuel("90", Categorie.ENVIE)),
                    NOVEMBRE, List.of(ponctuel("60", Categorie.ENVIE)),
                    DECEMBRE, List.of(ponctuel("30", Categorie.ENVIE))));

            assertThat(prevision.tendance())
                    .containsExactly(
                            tendance(Categorie.BESOIN, "0.00", "0.00", "0.00", "0.00"),
                            tendance(Categorie.ENVIE, "30.00", "56.67", "70.00", "60.00"),
                            tendance(Categorie.EPARGNE, "0.00", "0.00", "0.00", "0.00"));
        }

        @Test
        void fixe_et_ponctuels_meme_categorie() {
            // 40.50 + 19.50 en décembre -> moyenne 20.00, en plus du FIXE de janvier
            Prevision prevision = calculate(Map.of(
                    DECEMBRE,
                            List.of(
                                    fixe("650", Categorie.BESOIN),
                                    ponctuel("40.50", Categorie.BESOIN),
                                    ponctuel("19.50", Categorie.BESOIN)),
                    JANVIER, List.of(fixe("650", Categorie.BESOIN))));

            assertThat(prevision.mouvementsPrevus())
                    .containsExactly(
                            fixe("650", Categorie.BESOIN),
                            prevu("20.00", Categorie.BESOIN),
                            prevu("0.00", Categorie.ENVIE),
                            prevu("0.00", Categorie.EPARGNE));
        }
    }

    private static Prevision calculate(Map<YearMonth, List<MouvementResponse>> mouvementsParMois) {
        return CalculPrediction.calculatePrevision(JANVIER, mouvementsParMois);
    }

    private static MouvementResponse salaire(String montant) {
        return mouvement(montant, Sens.ENTREE, Recurrence.FIXE, null);
    }

    private static MouvementResponse fixe(String montant, Categorie categorie) {
        return mouvement(montant, Sens.DEPENSE, Recurrence.FIXE, categorie);
    }

    private static MouvementResponse ponctuel(String montant, Categorie categorie) {
        return mouvement(montant, Sens.DEPENSE, Recurrence.PONCTUEL, categorie);
    }

    /** Date sans effet : le calcul se fie au mois sous lequel le mouvement est rangé. */
    private static MouvementResponse mouvement(String montant, Sens sens, Recurrence recurrence, Categorie categorie) {
        return new MouvementResponse(
                1L, "libellé", new BigDecimal(montant), sens, recurrence, categorie, LocalDate.of(2026, 1, 1), null);
    }

    private static Tendance tendance(
            Categorie categorie, String septembre, String octobre, String novembre, String decembre) {
        return new Tendance(
                Sens.DEPENSE,
                categorie,
                List.of(
                        new MoyenneGlissante(SEPTEMBRE, new BigDecimal(septembre)),
                        new MoyenneGlissante(OCTOBRE, new BigDecimal(octobre)),
                        new MoyenneGlissante(NOVEMBRE, new BigDecimal(novembre)),
                        new MoyenneGlissante(DECEMBRE, new BigDecimal(decembre))));
    }

    private static MouvementResponse prevu(String montant, Categorie categorie) {
        return new MouvementResponse(
                null,
                "Prévision",
                new BigDecimal(montant),
                Sens.DEPENSE,
                Recurrence.PONCTUEL,
                categorie,
                LocalDate.of(2027, 1, 1),
                null);
    }
}

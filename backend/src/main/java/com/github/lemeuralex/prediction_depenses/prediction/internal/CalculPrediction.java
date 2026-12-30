package com.github.lemeuralex.prediction_depenses.prediction.internal;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import com.github.lemeuralex.prediction_depenses.prediction.MoyenneGlissante;
import com.github.lemeuralex.prediction_depenses.prediction.Tendance;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Gatherers;
import java.util.stream.Stream;

/**
 * Calculs de la prédiction : fonctions pures, sans Spring ni accès aux données.
 * Les revenus ponctuels sont exclus par prudence : seuls les revenus fixes sont prévus.
 */
public final class CalculPrediction {

    private static final int MOIS_HISTORIQUE = 6;
    private static final int MOIS_PAR_FENETRE = 3;

    private CalculPrediction() {}

    /** Mois précédant le mois prédit pris en compte dans la tendance, du plus ancien au plus récent. */
    public static List<YearMonth> getMoisHistorique(YearMonth mois) {
        return Stream.iterate(mois.minusMonths(MOIS_HISTORIQUE), m -> m.plusMonths(1))
                .limit(MOIS_HISTORIQUE)
                .toList();
    }

    /** @param mouvementsParMois mouvements du mois prédit et des mois d'historique ; un mois absent est vide */
    public static Prevision calculatePrevision(
            YearMonth mois, Map<YearMonth, List<MouvementResponse>> mouvementsParMois) {
        List<Tendance> tendances = Arrays.stream(Categorie.values())
                .map(categorie -> calculateTendance(mois, categorie, mouvementsParMois))
                .toList();

        Stream<MouvementResponse> fixes = mouvementsParMois.getOrDefault(mois, List.of()).stream()
                .filter(mouvement -> mouvement.recurrence() == Recurrence.FIXE);
        Stream<MouvementResponse> ponctuelsPrevus =
                tendances.stream().map(tendance -> createPonctuelPrevu(mois, tendance));

        return new Prevision(Stream.concat(fixes, ponctuelsPrevus).toList(), tendances);
    }

    private static Tendance calculateTendance(
            YearMonth mois, Categorie categorie, Map<YearMonth, List<MouvementResponse>> mouvementsParMois) {
        List<MoyenneGlissante> moyennes = getMoisHistorique(mois).stream()
                .gather(Gatherers.windowSliding(MOIS_PAR_FENETRE))
                .map(fenetre -> calculateMoyenne(fenetre, categorie, mouvementsParMois))
                .toList();
        return new Tendance(Sens.DEPENSE, categorie, moyennes);
    }

    private static MoyenneGlissante calculateMoyenne(
            List<YearMonth> fenetre, Categorie categorie, Map<YearMonth, List<MouvementResponse>> mouvementsParMois) {
        BigDecimal total = fenetre.stream()
                .flatMap(mois -> mouvementsParMois.getOrDefault(mois, List.of()).stream())
                .filter(mouvement -> mouvement.recurrence() == Recurrence.PONCTUEL
                        && mouvement.sens() == Sens.DEPENSE
                        && mouvement.categorie() == categorie)
                .map(MouvementResponse::montant)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // Une seule division, sur le total : pas de cumul d'arrondis
        BigDecimal moyenne = total.divide(BigDecimal.valueOf(MOIS_PAR_FENETRE), 2, RoundingMode.HALF_EVEN);
        return new MoyenneGlissante(fenetre.getLast(), moyenne);
    }

    /** La dernière fenêtre de la tendance couvre exactement les mois qui précèdent le mois prédit. */
    private static MouvementResponse createPonctuelPrevu(YearMonth mois, Tendance tendance) {
        return new MouvementResponse(
                null,
                "Prévision",
                tendance.moyennes().getLast().montant(),
                tendance.sens(),
                Recurrence.PONCTUEL,
                tendance.categorie(),
                mois.atDay(1),
                null);
    }
}

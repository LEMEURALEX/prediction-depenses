package com.github.lemeuralex.prediction_depenses.demonstration.internal;

import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** Mouvements du compte de démonstration : fonction pure, sans Spring ni accès aux données. */
public final class CalculExemples {

    private static final int MOIS_HISTORIQUE = 6;

    /** Dépenses ponctuelles d'un mois. */
    private record DepensesDuMois(
            int moisAvant,
            String courses,
            String sorties,
            @Nullable String epargne) {}

    private static final List<DepensesDuMois> DEPENSES_PONCTUELLES = List.of(
            new DepensesDuMois(6, "290.00", "380.00", "150.00"),
            new DepensesDuMois(5, "310.00", "420.00", "150.00"),
            new DepensesDuMois(4, "275.00", "700.00", null),
            new DepensesDuMois(3, "330.00", "390.00", "150.00"),
            new DepensesDuMois(2, "300.00", "450.00", "200.00"),
            new DepensesDuMois(1, "345.00", "520.00", "100.00"),
            new DepensesDuMois(0, "180.00", "210.00", null));

    private CalculExemples() {}

    /** Exemples des six mois précédents et du mois en cours, sans ponctuel postérieur à {@code aujourdhui}. */
    public static List<MouvementRequest> createExemples(LocalDate aujourdhui) {
        YearMonth moisEnCours = YearMonth.from(aujourdhui);
        Stream<MouvementRequest> ponctuels = Stream.concat(
                        DEPENSES_PONCTUELLES.stream().flatMap(depenses -> createPonctuels(moisEnCours, depenses)),
                        Stream.of(createPonctuel(
                                "Prime",
                                null,
                                "400.00",
                                moisEnCours.minusMonths(2).atDay(25))))
                .filter(ponctuel -> !ponctuel.dateMouvement().isAfter(aujourdhui));

        return Stream.concat(createFixes(moisEnCours.minusMonths(MOIS_HISTORIQUE)), ponctuels)
                .toList();
    }

    private static Stream<MouvementRequest> createFixes(YearMonth debut) {
        return Stream.of(
                createFixe("Salaire", null, "2300.00", debut.atDay(1)),
                createFixe("Loyer", Categorie.BESOIN, "720.00", debut.atDay(5)),
                createFixe("Électricité", Categorie.BESOIN, "65.00", debut.atDay(10)),
                createFixe("Internet et mobile", Categorie.BESOIN, "30.00", debut.atDay(12)),
                createFixe("Salle de sport", Categorie.ENVIE, "35.00", debut.atDay(3)),
                createFixe("Livret d'épargne", Categorie.EPARGNE, "200.00", debut.atDay(2)));
    }

    private static Stream<MouvementRequest> createPonctuels(YearMonth moisEnCours, DepensesDuMois depenses) {
        YearMonth mois = moisEnCours.minusMonths(depenses.moisAvant());
        Stream<MouvementRequest> courantes = Stream.of(
                createPonctuel("Courses", Categorie.BESOIN, depenses.courses(), mois.atDay(8)),
                createPonctuel("Sorties et loisirs", Categorie.ENVIE, depenses.sorties(), mois.atDay(14)));
        String epargne = depenses.epargne();
        return epargne == null
                ? courantes
                : Stream.concat(
                        courantes,
                        Stream.of(createPonctuel("Épargne vacances", Categorie.EPARGNE, epargne, mois.atDay(20))));
    }

    private static MouvementRequest createFixe(
            String libelle, @Nullable Categorie categorie, String montant, LocalDate date) {
        return createMouvement(libelle, Recurrence.FIXE, categorie, montant, date);
    }

    private static MouvementRequest createPonctuel(
            String libelle, @Nullable Categorie categorie, String montant, LocalDate date) {
        return createMouvement(libelle, Recurrence.PONCTUEL, categorie, montant, date);
    }

    /** Sans catégorie, le mouvement est une entrée. */
    private static MouvementRequest createMouvement(
            String libelle, Recurrence recurrence, @Nullable Categorie categorie, String montant, LocalDate date) {
        Sens sens = categorie == null ? Sens.ENTREE : Sens.DEPENSE;
        return new MouvementRequest(libelle, new BigDecimal(montant), sens, recurrence, categorie, date, null);
    }
}

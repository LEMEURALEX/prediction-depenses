package com.github.lemeuralex.prediction_depenses.demonstration.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CalculExemplesTest {

    @Nested
    class Accepte {

        @Test
        void premier_du_mois_et_changement_annee() {
            assertThat(decrire(LocalDate.of(2027, 1, 1)))
                    .containsExactlyInAnyOrder(
                            "2026-07-01 FIXE ENTREE null 2300.00 Salaire",
                            "2026-07-05 FIXE DEPENSE BESOIN 720.00 Loyer",
                            "2026-07-10 FIXE DEPENSE BESOIN 65.00 Électricité",
                            "2026-07-12 FIXE DEPENSE BESOIN 30.00 Internet et mobile",
                            "2026-07-03 FIXE DEPENSE ENVIE 35.00 Salle de sport",
                            "2026-07-02 FIXE DEPENSE EPARGNE 200.00 Livret d'épargne",
                            "2026-07-08 PONCTUEL DEPENSE BESOIN 290.00 Courses",
                            "2026-07-14 PONCTUEL DEPENSE ENVIE 380.00 Sorties et loisirs",
                            "2026-07-20 PONCTUEL DEPENSE EPARGNE 150.00 Épargne vacances",
                            "2026-08-08 PONCTUEL DEPENSE BESOIN 310.00 Courses",
                            "2026-08-14 PONCTUEL DEPENSE ENVIE 420.00 Sorties et loisirs",
                            "2026-08-20 PONCTUEL DEPENSE EPARGNE 150.00 Épargne vacances",
                            "2026-09-08 PONCTUEL DEPENSE BESOIN 275.00 Courses",
                            "2026-09-14 PONCTUEL DEPENSE ENVIE 700.00 Sorties et loisirs",
                            "2026-10-08 PONCTUEL DEPENSE BESOIN 330.00 Courses",
                            "2026-10-14 PONCTUEL DEPENSE ENVIE 390.00 Sorties et loisirs",
                            "2026-10-20 PONCTUEL DEPENSE EPARGNE 150.00 Épargne vacances",
                            "2026-11-08 PONCTUEL DEPENSE BESOIN 300.00 Courses",
                            "2026-11-14 PONCTUEL DEPENSE ENVIE 450.00 Sorties et loisirs",
                            "2026-11-20 PONCTUEL DEPENSE EPARGNE 200.00 Épargne vacances",
                            "2026-11-25 PONCTUEL ENTREE null 400.00 Prime",
                            "2026-12-08 PONCTUEL DEPENSE BESOIN 345.00 Courses",
                            "2026-12-14 PONCTUEL DEPENSE ENVIE 520.00 Sorties et loisirs",
                            "2026-12-20 PONCTUEL DEPENSE EPARGNE 100.00 Épargne vacances");
        }

        @Test
        void trente_et_un_avec_mois_precedents_plus_courts() {
            assertThat(decrire(LocalDate.of(2027, 3, 31)))
                    .hasSize(26)
                    .contains(
                            "2026-09-01 FIXE ENTREE null 2300.00 Salaire",
                            "2027-01-25 PONCTUEL ENTREE null 400.00 Prime",
                            "2027-02-20 PONCTUEL DEPENSE EPARGNE 100.00 Épargne vacances",
                            "2027-03-08 PONCTUEL DEPENSE BESOIN 180.00 Courses",
                            "2027-03-14 PONCTUEL DEPENSE ENVIE 210.00 Sorties et loisirs");
        }

        @ParameterizedTest
        @CsvSource({"2027-01-07, 24", "2027-01-08, 25", "2027-01-13, 25", "2027-01-14, 26"})
        void ponctuels_jusqu_au_jour_courant(LocalDate aujourdhui, int nombre) {
            assertThat(CalculExemples.createExemples(aujourdhui)).hasSize(nombre);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2027-01-01", "2027-03-31"})
        void validations_de_mouvement_request(LocalDate aujourdhui) {
            try (ValidatorFactory fabrique = Validation.buildDefaultValidatorFactory()) {
                Validator validator = fabrique.getValidator();

                assertThat(CalculExemples.createExemples(aujourdhui))
                        .isNotEmpty()
                        .allSatisfy(exemple ->
                                assertThat(validator.validate(exemple)).isEmpty());
            }
        }
    }

    private static List<String> decrire(LocalDate aujourdhui) {
        return CalculExemples.createExemples(aujourdhui).stream()
                .map(CalculExemplesTest::decrire)
                .toList();
    }

    private static String decrire(MouvementRequest exemple) {
        assertThat(exemple.dateFin()).isNull();
        return "%s %s %s %s %s %s"
                .formatted(
                        exemple.dateMouvement(),
                        exemple.recurrence(),
                        exemple.sens(),
                        exemple.categorie(),
                        exemple.montant(),
                        exemple.libelle());
    }
}

package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MouvementRequestTest {

    private static final String HORS_PLAGE = "la date doit être comprise entre le 01/01/2000 et le 31/12/2100";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 5);
    private static final BigDecimal MONTANT = new BigDecimal("650.00");

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void ouvrirValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void fermerValidator() {
        validatorFactory.close();
    }

    @Nested
    class Accepte {

        @Test
        void depense_avec_categorie() {
            assertThat(champsEnErreur(depense("Loyer", MONTANT))).isEmpty();
        }

        @Test
        void entree_sans_categorie() {
            assertThat(champsEnErreur(mouvement(Sens.ENTREE, null))).isEmpty();
        }

        @Test
        void libelle_de_255_caracteres() {
            assertThat(champsEnErreur(depense("a".repeat(255), MONTANT))).isEmpty();
        }

        @Test
        void montant_minimal() {
            assertThat(champsEnErreur(depense("Loyer", new BigDecimal("0.01")))).isEmpty();
        }

        @Test
        void montant_a_dix_chiffres_avant_virgule() {
            assertThat(champsEnErreur(depense("Loyer", new BigDecimal("9999999999.99"))))
                    .isEmpty();
        }

        @Test
        void fixe_avec_date_fin() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, DATE, LocalDate.of(2027, 6, 30))))
                    .isEmpty();
        }

        @Test
        void date_fin_egale_a_date_mouvement() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, DATE, DATE))).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01-01", "2100-12-31"})
        void date_mouvement_limite(LocalDate date) {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, date, null))).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01-01", "2100-12-31"})
        void date_fin_limite(LocalDate date) {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, LocalDate.of(2000, 1, 1), date)))
                    .isEmpty();
        }
    }

    @Nested
    class Refuse {

        @ParameterizedTest
        @ValueSource(strings = {"1999-12-31", "2101-01-01"})
        void date_mouvement_hors_plage(LocalDate date) {
            verifierRefus(avecDateFin(Recurrence.FIXE, date, null), "dateMouvement", HORS_PLAGE);
        }

        @Test
        void date_fin_lendemain_de_limite() {
            verifierRefus(avecDateFin(Recurrence.FIXE, DATE, LocalDate.of(2101, 1, 1)), "dateFin", HORS_PLAGE);
        }

        @Test
        void date_fin_veille_de_limite() {
            // Forcément antérieure à toute date de mouvement acceptée : une erreur par règle non respectée
            assertThat(validator.validate(
                            avecDateFin(Recurrence.FIXE, LocalDate.of(2000, 1, 1), LocalDate.of(1999, 12, 31))))
                    .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
                    .containsExactlyInAnyOrder(
                            tuple("dateFin", HORS_PLAGE),
                            tuple("dateFin", "la date de fin ne doit pas être antérieure à la date du mouvement"));
        }

        @Test
        void libelle_absent() {
            verifierRefus(depense(null, MONTANT), "libelle", "le libellé est obligatoire");
        }

        @Test
        void libelle_compose_uniquement_d_espaces() {
            verifierRefus(depense("   ", MONTANT), "libelle", "le libellé est obligatoire");
        }

        @Test
        void libelle_de_plus_de_255_caracteres() {
            verifierRefus(
                    depense("a".repeat(256), MONTANT), "libelle", "le libellé ne doit pas dépasser 255 caractères");
        }

        @Test
        void montant_absent() {
            verifierRefus(depense("Loyer", null), "montant", "le montant est obligatoire");
        }

        @Test
        void montant_a_zero() {
            verifierRefus(depense("Loyer", BigDecimal.ZERO), "montant", "le montant doit être supérieur à 0");
        }

        @Test
        void montant_negatif() {
            verifierRefus(depense("Loyer", new BigDecimal("-650.00")), "montant", "le montant doit être supérieur à 0");
        }

        @Test
        void montant_a_onze_chiffres_avant_virgule() {
            verifierRefus(
                    depense("Loyer", new BigDecimal("10000000000.00")),
                    "montant",
                    "le montant doit avoir au plus 10 chiffres avant la virgule et 2 après");
        }

        @Test
        void montant_a_trois_decimales() {
            verifierRefus(
                    depense("Loyer", new BigDecimal("650.001")),
                    "montant",
                    "le montant doit avoir au plus 10 chiffres avant la virgule et 2 après");
        }

        @Test
        void sens_absent_sans_erreur_sur_categorie() {
            verifierRefus(mouvement(null, Categorie.BESOIN), "sens", "le sens est obligatoire");
        }

        @Test
        void recurrence_absente() {
            verifierRefus(avecDateFin(null, DATE, null), "recurrence", "la récurrence est obligatoire");
        }

        @Test
        void date_absente() {
            verifierRefus(
                    avecDateFin(Recurrence.FIXE, null, null), "dateMouvement", "la date du mouvement est obligatoire");
        }

        @Test
        void depense_sans_categorie() {
            assertThat(champsEnErreur(mouvement(Sens.DEPENSE, null))).containsExactly("categorie");
        }

        @Test
        void entree_avec_categorie() {
            assertThat(champsEnErreur(mouvement(Sens.ENTREE, Categorie.BESOIN))).containsExactly("categorie");
        }

        @Test
        void ponctuel_avec_date_fin() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.PONCTUEL, DATE, LocalDate.of(2027, 6, 30))))
                    .containsExactly("dateFin");
        }

        @Test
        void date_fin_veille_de_date_mouvement() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, DATE, LocalDate.of(2026, 12, 4))))
                    .containsExactly("dateFin");
        }

        @Test
        void ponctuel_avec_date_fin_veille_de_date_mouvement() {
            // Une erreur par règle non respectée
            assertThat(champsEnErreur(avecDateFin(Recurrence.PONCTUEL, DATE, LocalDate.of(2026, 12, 4))))
                    .containsExactly("dateFin", "dateFin");
        }

        @Test
        void recurrence_absente_sans_erreur_sur_date_fin() {
            assertThat(champsEnErreur(avecDateFin(null, DATE, LocalDate.of(2027, 6, 30))))
                    .containsExactly("recurrence");
        }

        @Test
        void date_mouvement_absente_sans_erreur_sur_date_fin() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, null, LocalDate.of(2027, 6, 30))))
                    .containsExactly("dateMouvement");
        }
    }

    private MouvementRequest mouvement(Sens sens, Categorie categorie) {
        return new MouvementRequest("Loyer", MONTANT, sens, Recurrence.FIXE, categorie, DATE, null);
    }

    private MouvementRequest depense(String libelle, BigDecimal montant) {
        return new MouvementRequest(libelle, montant, Sens.DEPENSE, Recurrence.FIXE, Categorie.BESOIN, DATE, null);
    }

    private MouvementRequest avecDateFin(Recurrence recurrence, LocalDate dateMouvement, LocalDate dateFin) {
        return new MouvementRequest(
                "Loyer", MONTANT, Sens.DEPENSE, recurrence, Categorie.BESOIN, dateMouvement, dateFin);
    }

    private void verifierRefus(MouvementRequest request, String champ, String message) {
        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .containsExactly(tuple(champ, message));
    }

    private List<String> champsEnErreur(MouvementRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();
    }
}

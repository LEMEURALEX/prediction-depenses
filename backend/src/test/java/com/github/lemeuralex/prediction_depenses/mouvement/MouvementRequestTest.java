package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;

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

class MouvementRequestTest {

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
        void fixe_avec_date_fin() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, DATE, LocalDate.of(2027, 6, 30))))
                    .isEmpty();
        }

        @Test
        void date_fin_egale_a_date_mouvement() {
            assertThat(champsEnErreur(avecDateFin(Recurrence.FIXE, DATE, DATE))).isEmpty();
        }
    }

    @Nested
    class Refuse {

        @Test
        void libelle_absent() {
            assertThat(champsEnErreur(depense(null, MONTANT))).containsExactly("libelle");
        }

        @Test
        void libelle_compose_uniquement_d_espaces() {
            assertThat(champsEnErreur(depense("   ", MONTANT))).containsExactly("libelle");
        }

        @Test
        void libelle_de_plus_de_255_caracteres() {
            assertThat(champsEnErreur(depense("a".repeat(256), MONTANT))).containsExactly("libelle");
        }

        @Test
        void montant_absent() {
            assertThat(champsEnErreur(depense("Loyer", null))).containsExactly("montant");
        }

        @Test
        void montant_a_zero() {
            assertThat(champsEnErreur(depense("Loyer", BigDecimal.ZERO))).containsExactly("montant");
        }

        @Test
        void montant_a_trois_decimales() {
            assertThat(champsEnErreur(depense("Loyer", new BigDecimal("650.001"))))
                    .containsExactly("montant");
        }

        @Test
        void sens_absent_sans_erreur_sur_categorie() {
            assertThat(champsEnErreur(mouvement(null, Categorie.BESOIN))).containsExactly("sens");
        }

        @Test
        void recurrence_absente() {
            assertThat(champsEnErreur(
                            new MouvementRequest("Loyer", MONTANT, Sens.DEPENSE, null, Categorie.BESOIN, DATE, null)))
                    .containsExactly("recurrence");
        }

        @Test
        void date_absente() {
            assertThat(champsEnErreur(new MouvementRequest(
                            "Loyer", MONTANT, Sens.DEPENSE, Recurrence.FIXE, Categorie.BESOIN, null, null)))
                    .containsExactly("dateMouvement");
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

    private List<String> champsEnErreur(MouvementRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();
    }
}

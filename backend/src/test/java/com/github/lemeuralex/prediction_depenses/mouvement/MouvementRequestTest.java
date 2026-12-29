package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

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
            assertThat(champsEnErreur(depense("Loyer", new BigDecimal("650.001")))).containsExactly("montant");
        }

        @Test
        void sens_absent_sans_erreur_sur_categorie() {
            assertThat(champsEnErreur(mouvement(null, Categorie.BESOIN))).containsExactly("sens");
        }

        @Test
        void recurrence_absente() {
            assertThat(champsEnErreur(new MouvementRequest(
                    "Loyer", MONTANT, Sens.DEPENSE, null, Categorie.BESOIN, DATE, null))).containsExactly("recurrence");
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
            assertThat(champsEnErreur(mouvement(Sens.ENTREE, Categorie.BESOIN)))
                    .containsExactly("categorie");
        }
    }

    private MouvementRequest mouvement(Sens sens, Categorie categorie) {
        return new MouvementRequest("Loyer", MONTANT, sens, Recurrence.FIXE, categorie, DATE, null);
    }

    private MouvementRequest depense(String libelle, BigDecimal montant) {
        return new MouvementRequest(libelle, montant, Sens.DEPENSE, Recurrence.FIXE, Categorie.BESOIN, DATE, null);
    }

    private List<String> champsEnErreur(MouvementRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();
    }
}

package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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

    @Test
    void accepte_une_depense_avec_categorie() {
        assertThat(champsEnErreur(depense("Loyer", MONTANT))).isEmpty();
    }

    @Test
    void accepte_une_entree_sans_categorie() {
        assertThat(champsEnErreur(new MouvementRequest(
                "Salaire", MONTANT, Sens.ENTREE, Recurrence.FIXE, null, DATE))).isEmpty();
    }

    @Test
    void refuse_un_libelle_absent() {
        assertThat(champsEnErreur(depense(null, MONTANT))).containsExactly("libelle");
    }

    @Test
    void refuse_un_libelle_de_plus_de_255_caracteres() {
        assertThat(champsEnErreur(depense("a".repeat(255), MONTANT))).isEmpty();
        assertThat(champsEnErreur(depense("a".repeat(256), MONTANT))).containsExactly("libelle");
    }

    @Test
    void refuse_un_montant_absent() {
        assertThat(champsEnErreur(depense("Loyer", null))).containsExactly("montant");
    }

    @Test
    void refuse_un_montant_a_trois_decimales() {
        assertThat(champsEnErreur(depense("Loyer", new BigDecimal("650.001")))).containsExactly("montant");
    }

    @Test
    void refuse_un_sens_absent_avec_une_seule_erreur() {
        assertThat(champsEnErreur(new MouvementRequest(
                "Loyer", MONTANT, null, Recurrence.FIXE, Categorie.BESOIN, DATE))).containsExactly("sens");
    }

    @Test
    void refuse_une_recurrence_absente() {
        assertThat(champsEnErreur(new MouvementRequest(
                "Loyer", MONTANT, Sens.DEPENSE, null, Categorie.BESOIN, DATE))).containsExactly("recurrence");
    }

    @Test
    void refuse_une_date_absente() {
        assertThat(champsEnErreur(new MouvementRequest(
                "Loyer", MONTANT, Sens.DEPENSE, Recurrence.FIXE, Categorie.BESOIN, null)))
                .containsExactly("dateMouvement");
    }

    private MouvementRequest depense(String libelle, BigDecimal montant) {
        return new MouvementRequest(libelle, montant, Sens.DEPENSE, Recurrence.FIXE, Categorie.BESOIN, DATE);
    }

    private List<String> champsEnErreur(MouvementRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();
    }
}

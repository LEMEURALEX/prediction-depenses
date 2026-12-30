package com.github.lemeuralex.prediction_depenses.utilisateur;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SuppressionCompteRequestTest {

    private static final String MOT_DE_PASSE_OBLIGATOIRE = "le mot de passe est obligatoire";
    private static final String MOT_DE_PASSE_TROP_LONG = "le mot de passe ne doit pas dépasser 72 octets en UTF-8";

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

        @ParameterizedTest
        @ValueSource(ints = {1, 72})
        void longueur_limite(int octets) {
            assertThat(validator.validate(new SuppressionCompteRequest("a".repeat(octets))))
                    .isEmpty();
        }

        @Test
        void mot_de_passe_accentue_de_72_octets() {
            assertThat(validator.validate(new SuppressionCompteRequest("é".repeat(36))))
                    .isEmpty();
        }

        @Test
        void to_string_sans_valeur_saisie() {
            assertThat(new SuppressionCompteRequest("correct cheval pile").toString())
                    .doesNotContain("correct cheval pile");
        }
    }

    @Nested
    class Refuse {

        @Test
        void mot_de_passe_absent() {
            verifierRefus(null, MOT_DE_PASSE_OBLIGATOIRE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void mot_de_passe_vide(String motDePasse) {
            verifierRefus(motDePasse, MOT_DE_PASSE_OBLIGATOIRE);
        }

        @Test
        void mot_de_passe_de_73_octets() {
            verifierRefus("a".repeat(73), MOT_DE_PASSE_TROP_LONG);
        }

        @Test
        void mot_de_passe_accentue_de_74_octets() {
            verifierRefus("é".repeat(37), MOT_DE_PASSE_TROP_LONG);
        }
    }

    private static void verifierRefus(String motDePasse, String message) {
        assertThat(validator.validate(new SuppressionCompteRequest(motDePasse)))
                .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .containsExactly(tuple("motDePasse", message));
    }
}

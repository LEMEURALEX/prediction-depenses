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

class ConnexionRequestTest {

    private static final String EMAIL = "alice@exemple.fr";
    private static final String MOT_DE_PASSE = "correct cheval pile";

    private static final String EMAIL_OBLIGATOIRE = "l'email est obligatoire";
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

        @Test
        void email_de_254_caracteres() {
            verifierAcceptation(new ConnexionRequest(emailDeLongueur(254), MOT_DE_PASSE));
        }

        @Test
        void email_avec_espaces_et_majuscules_normalise() {
            ConnexionRequest request = new ConnexionRequest("  Alice@Exemple.FR \t", MOT_DE_PASSE);

            verifierAcceptation(request);
            assertThat(request.email()).isEqualTo(EMAIL);
        }

        @Test
        void mot_de_passe_d_un_caractere() {
            // Longueur minimale réservée à l'inscription
            verifierAcceptation(new ConnexionRequest(EMAIL, "a"));
        }

        @Test
        void mot_de_passe_de_72_octets() {
            verifierAcceptation(new ConnexionRequest(EMAIL, "a".repeat(72)));
        }

        @Test
        void to_string_sans_valeur_saisie() {
            assertThat(new ConnexionRequest(EMAIL, MOT_DE_PASSE).toString()).doesNotContain(EMAIL, MOT_DE_PASSE);
        }
    }

    @Nested
    class Refuse {

        @Test
        void email_absent() {
            verifierRefus(new ConnexionRequest(null, MOT_DE_PASSE), "email", EMAIL_OBLIGATOIRE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void email_vide(String email) {
            verifierRefus(new ConnexionRequest(email, MOT_DE_PASSE), "email", EMAIL_OBLIGATOIRE);
        }

        @Test
        void email_mal_forme() {
            verifierRefus(new ConnexionRequest("alice@", MOT_DE_PASSE), "email", "l'email n'est pas valide");
        }

        @Test
        void email_de_255_caracteres() {
            verifierRefus(
                    new ConnexionRequest(emailDeLongueur(255), MOT_DE_PASSE),
                    "email",
                    "l'email ne doit pas dépasser 254 caractères");
        }

        @Test
        void mot_de_passe_absent() {
            verifierRefus(new ConnexionRequest(EMAIL, null), "motDePasse", MOT_DE_PASSE_OBLIGATOIRE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void mot_de_passe_vide(String motDePasse) {
            verifierRefus(new ConnexionRequest(EMAIL, motDePasse), "motDePasse", MOT_DE_PASSE_OBLIGATOIRE);
        }

        @Test
        void mot_de_passe_de_73_octets() {
            verifierRefus(new ConnexionRequest(EMAIL, "a".repeat(73)), "motDePasse", MOT_DE_PASSE_TROP_LONG);
        }
    }

    /** Email valide : 64 caractères au plus avant le @, et 63 au plus entre deux points après. */
    private static String emailDeLongueur(int longueur) {
        String debut = "a".repeat(64) + "@" + ("b".repeat(60) + ".").repeat(3);
        return debut + "c".repeat(longueur - debut.length());
    }

    private void verifierAcceptation(ConnexionRequest request) {
        assertThat(validator.validate(request)).isEmpty();
    }

    private void verifierRefus(ConnexionRequest request, String champ, String message) {
        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .containsExactly(tuple(champ, message));
    }
}

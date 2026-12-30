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

class UtilisateurRequestTest {

    private static final String EMAIL = "alice@exemple.fr";
    private static final String MOT_DE_PASSE = "correct cheval pile";

    private static final String EMAIL_OBLIGATOIRE = "l'email est obligatoire";
    private static final String EMAIL_INVALIDE = "l'email n'est pas valide";
    private static final String MOT_DE_PASSE_OBLIGATOIRE = "le mot de passe est obligatoire";
    private static final String MOT_DE_PASSE_TROP_COURT = "le mot de passe doit avoir au moins 12 caractères";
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
            verifierAcceptation(new UtilisateurRequest(emailDeLongueur(254), MOT_DE_PASSE));
        }

        @Test
        void email_avec_espaces_et_majuscules_normalise() {
            UtilisateurRequest request = new UtilisateurRequest("  Alice@Exemple.FR \t", MOT_DE_PASSE);

            verifierAcceptation(request);
            assertThat(request.email()).isEqualTo("alice@exemple.fr");
        }

        @Test
        void mot_de_passe_de_12_caracteres() {
            verifierAcceptation(new UtilisateurRequest(EMAIL, "a".repeat(12)));
        }

        @Test
        void mot_de_passe_accentue_de_12_caracteres() {
            verifierAcceptation(new UtilisateurRequest(EMAIL, "é".repeat(12)));
        }

        @Test
        void mot_de_passe_de_72_octets() {
            verifierAcceptation(new UtilisateurRequest(EMAIL, "a".repeat(72)));
        }

        @Test
        void mot_de_passe_accentue_de_72_octets() {
            // 36 caractères de 2 octets
            verifierAcceptation(new UtilisateurRequest(EMAIL, "é".repeat(36)));
        }

        @Test
        void mot_de_passe_entoure_d_espaces_conserves() {
            String motDePasse = "  " + MOT_DE_PASSE + "  ";
            UtilisateurRequest request = new UtilisateurRequest(EMAIL, motDePasse);

            verifierAcceptation(request);
            assertThat(request.motDePasse()).isEqualTo(motDePasse);
        }

        @Test
        void to_string_sans_valeur_saisie() {
            assertThat(new UtilisateurRequest(EMAIL, MOT_DE_PASSE).toString()).doesNotContain(EMAIL, MOT_DE_PASSE);
        }
    }

    @Nested
    class Refuse {

        @Test
        void email_absent() {
            verifierRefus(new UtilisateurRequest(null, MOT_DE_PASSE), "email", EMAIL_OBLIGATOIRE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void email_vide(String email) {
            verifierRefus(new UtilisateurRequest(email, MOT_DE_PASSE), "email", EMAIL_OBLIGATOIRE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"alice", "alice@", "@exemple.fr", "alice@@exemple.fr", "ali ce@exemple.fr"})
        void email_mal_forme(String email) {
            verifierRefus(new UtilisateurRequest(email, MOT_DE_PASSE), "email", EMAIL_INVALIDE);
        }

        @Test
        void email_de_255_caracteres() {
            verifierRefus(
                    new UtilisateurRequest(emailDeLongueur(255), MOT_DE_PASSE),
                    "email",
                    "l'email ne doit pas dépasser 254 caractères");
        }

        @Test
        void mot_de_passe_absent() {
            verifierRefus(new UtilisateurRequest(EMAIL, null), "motDePasse", MOT_DE_PASSE_OBLIGATOIRE);
        }

        @Test
        void mot_de_passe_compose_uniquement_d_espaces() {
            verifierRefus(new UtilisateurRequest(EMAIL, " ".repeat(12)), "motDePasse", MOT_DE_PASSE_OBLIGATOIRE);
        }

        @Test
        void mot_de_passe_de_11_caracteres() {
            verifierRefus(new UtilisateurRequest(EMAIL, "a".repeat(11)), "motDePasse", MOT_DE_PASSE_TROP_COURT);
        }

        @Test
        void mot_de_passe_accentue_de_11_caracteres() {
            // 22 octets : le minimum porte bien sur les caractères
            verifierRefus(new UtilisateurRequest(EMAIL, "é".repeat(11)), "motDePasse", MOT_DE_PASSE_TROP_COURT);
        }

        @Test
        void mot_de_passe_de_73_octets() {
            verifierRefus(new UtilisateurRequest(EMAIL, "a".repeat(73)), "motDePasse", MOT_DE_PASSE_TROP_LONG);
        }

        @Test
        void mot_de_passe_accentue_de_73_octets() {
            // 37 caractères seulement : le maximum porte bien sur les octets
            verifierRefus(new UtilisateurRequest(EMAIL, "é".repeat(36) + "a"), "motDePasse", MOT_DE_PASSE_TROP_LONG);
        }
    }

    /** Email valide : 64 caractères au plus avant le @, et 63 au plus entre deux points après. */
    private static String emailDeLongueur(int longueur) {
        String debut = "a".repeat(64) + "@" + ("b".repeat(60) + ".").repeat(3);
        return debut + "c".repeat(longueur - debut.length());
    }

    private void verifierAcceptation(UtilisateurRequest request) {
        assertThat(validator.validate(request)).isEmpty();
    }

    private void verifierRefus(UtilisateurRequest request, String champ, String message) {
        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .containsExactly(tuple(champ, message));
    }
}

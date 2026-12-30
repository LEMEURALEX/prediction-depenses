package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class UtilisateurRepositoryTest {

    private static final String EMPREINTE = "$2a$10$empreinte";

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private EntityManager entityManager;

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void utilisateur_complet() {
                Utilisateur relu = enregistrerEtRelire(new Utilisateur("alice@exemple.fr", EMPREINTE));

                assertThat(relu.getEmail()).isEqualTo("alice@exemple.fr");
                assertThat(relu.getMotDePasse()).isEqualTo(EMPREINTE);
            }

            @Test
            void email_de_254_caracteres() {
                String email = "a".repeat(254);

                assertThat(enregistrerEtRelire(new Utilisateur(email, EMPREINTE))
                                .getEmail())
                        .isEqualTo(email);
            }

            @Test
            void empreinte_de_255_caracteres() {
                String empreinte = "a".repeat(255);

                assertThat(enregistrerEtRelire(new Utilisateur("alice@exemple.fr", empreinte))
                                .getMotDePasse())
                        .isEqualTo(empreinte);
            }
        }

        @Nested
        class Refuse {

            @Test
            void email_deja_utilise() {
                utilisateurRepository.saveAndFlush(new Utilisateur("alice@exemple.fr", EMPREINTE));

                verifierRefus(new Utilisateur("alice@exemple.fr", EMPREINTE), "unique_utilisateur_email");
            }

            @Test
            void email_avec_majuscule() {
                verifierRefus(new Utilisateur("Alice@exemple.fr", EMPREINTE), "check_utilisateur_email_minuscules");
            }

            @Test
            void email_de_255_caracteres() {
                verifierRefus(new Utilisateur("a".repeat(255), EMPREINTE), "character varying(254)");
            }

            @Test
            void email_absent() {
                verifierRefus(new Utilisateur(null, EMPREINTE), "email");
            }

            @Test
            void empreinte_de_256_caracteres() {
                verifierRefus(new Utilisateur("alice@exemple.fr", "a".repeat(256)), "character varying(255)");
            }

            @Test
            void empreinte_absente() {
                verifierRefus(new Utilisateur("alice@exemple.fr", null), "mot_de_passe");
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void email_connu() {
                enregistrerEtRelire(new Utilisateur("alice@exemple.fr", EMPREINTE));

                assertThat(utilisateurRepository.findByEmail("alice@exemple.fr"))
                        .get()
                        .extracting(Utilisateur::getEmail)
                        .isEqualTo("alice@exemple.fr");
            }
        }

        @Nested
        class Refuse {

            @Test
            void email_inconnu() {
                enregistrerEtRelire(new Utilisateur("alice@exemple.fr", EMPREINTE));

                assertThat(utilisateurRepository.findByEmail("bob@exemple.fr")).isEmpty();
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void id_connu_sans_toucher_autre_utilisateur() {
                Long idAlice = enregistrerEtRelire(new Utilisateur("alice@exemple.fr", EMPREINTE))
                        .getId();
                Long idBob = enregistrerEtRelire(new Utilisateur("bob@exemple.fr", EMPREINTE))
                        .getId();

                assertThat(utilisateurRepository.deleteUtilisateurById(idAlice)).isEqualTo(1);

                entityManager.clear();
                assertThat(utilisateurRepository.existsById(idAlice)).isFalse();
                assertThat(utilisateurRepository.existsById(idBob)).isTrue();
            }
        }

        @Nested
        class Refuse {

            @Test
            void id_inconnu() {
                // Les ids générés commencent à 1
                assertThat(utilisateurRepository.deleteUtilisateurById(0L)).isZero();
            }
        }
    }

    private void verifierRefus(Utilisateur utilisateur, String cause) {
        assertThatThrownBy(() -> utilisateurRepository.saveAndFlush(utilisateur))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(cause);
    }

    private Utilisateur enregistrerEtRelire(Utilisateur utilisateur) {
        Long id = utilisateurRepository.saveAndFlush(utilisateur).getId();
        // Vide le cache d'Hibernate : sans ça, findById renvoie l'objet en mémoire sans lire la base
        entityManager.clear();
        return utilisateurRepository.findById(id).orElseThrow();
    }
}

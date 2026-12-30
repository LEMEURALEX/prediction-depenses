package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;

/** Deux utilisateurs en base, chacun avec un mouvement fixe et un mouvement ponctuel du même mois. */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class MouvementProprietaireTest {

    private static final LocalDate DEBUT = LocalDate.of(2026, 12, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private EntityManager entityManager;

    private Long idAlice;
    private Long idBob;
    private Long idMouvementAlice;

    @BeforeEach
    void preparer() {
        idAlice = enregistrerUtilisateur("alice@exemple.fr");
        idBob = enregistrerUtilisateur("bob@exemple.fr");
        idMouvementAlice = enregistrerMouvement(idAlice, "fixe Alice", Recurrence.FIXE);
        enregistrerMouvement(idAlice, "ponctuel Alice", Recurrence.PONCTUEL);
        enregistrerMouvement(idBob, "fixe Bob", Recurrence.FIXE);
        enregistrerMouvement(idBob, "ponctuel Bob", Recurrence.PONCTUEL);
        entityManager.clear();
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void mouvements_de_chaque_utilisateur() {
                assertThat(mouvementRepository.findByUtilisateurId(idAlice))
                        .extracting(Mouvement::getLibelle)
                        .containsExactlyInAnyOrder("fixe Alice", "ponctuel Alice");
                assertThat(mouvementRepository.findByUtilisateurId(idBob))
                        .extracting(Mouvement::getLibelle)
                        .containsExactlyInAnyOrder("fixe Bob", "ponctuel Bob");
            }

            @Test
            void periode_de_chaque_utilisateur() {
                assertThat(mouvementRepository.findByPeriode(idAlice, DEBUT, FIN))
                        .extracting(Mouvement::getLibelle)
                        .containsExactly("fixe Alice", "ponctuel Alice");
                assertThat(mouvementRepository.findByPeriode(idBob, DEBUT, FIN))
                        .extracting(Mouvement::getLibelle)
                        .containsExactly("fixe Bob", "ponctuel Bob");
            }

            @Test
            void id_du_proprietaire() {
                assertThat(mouvementRepository.findByIdAndUtilisateurId(idMouvementAlice, idAlice))
                        .get()
                        .extracting(Mouvement::getLibelle)
                        .isEqualTo("fixe Alice");
            }
        }

        @Nested
        class Refuse {

            @Test
            void id_d_un_autre_utilisateur() {
                assertThat(mouvementRepository.findByIdAndUtilisateurId(idMouvementAlice, idBob))
                        .isEmpty();
            }
        }
    }

    @Nested
    class Update {

        @Nested
        class Refuse {

            @Test
            void proprietaire_change_dans_entite() {
                Mouvement mouvement =
                        mouvementRepository.findById(idMouvementAlice).orElseThrow();
                // Aucune méthode ne le permet : seule la réflexion peut simuler une erreur de code
                ReflectionTestUtils.setField(mouvement, "utilisateurId", idBob);
                ReflectionTestUtils.setField(mouvement, "libelle", "modifié");
                mouvementRepository.flush();
                entityManager.clear();

                Mouvement relu = mouvementRepository.findById(idMouvementAlice).orElseThrow();
                // Preuve que la modification a bien été envoyée à la base
                assertThat(relu.getLibelle()).isEqualTo("modifié");
                assertThat(relu.getUtilisateurId()).isEqualTo(idAlice);
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void utilisateur_supprime_avec_ses_seuls_mouvements() {
                utilisateurRepository.deleteById(idAlice);
                utilisateurRepository.flush();
                entityManager.clear();

                assertThat(mouvementRepository.findAll())
                        .extracting(Mouvement::getLibelle)
                        .containsExactlyInAnyOrder("fixe Bob", "ponctuel Bob");
            }
        }
    }

    private Long enregistrerUtilisateur(String email) {
        return utilisateurRepository.save(new Utilisateur(email, "empreinte")).getId();
    }

    private Long enregistrerMouvement(Long idUtilisateur, String libelle, Recurrence recurrence) {
        return mouvementRepository
                .saveAndFlush(new Mouvement(
                        idUtilisateur,
                        libelle,
                        new BigDecimal("100.50"),
                        Sens.DEPENSE,
                        recurrence,
                        Categorie.BESOIN,
                        LocalDate.of(2026, 12, 5),
                        null))
                .getId();
    }
}

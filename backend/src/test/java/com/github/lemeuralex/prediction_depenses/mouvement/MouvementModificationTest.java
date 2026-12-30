package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sans transaction de test : le service ouvre et valide la sienne, comme en production.
 * Sinon, le test passerait même si {@code @Transactional} manquait sur le service.
 */
@DataJpaTest
@Import({TestcontainersConfiguration.class, MouvementService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MouvementModificationTest {

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private MouvementService mouvementService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private UtilisateurService utilisateurService;

    private Long idUtilisateur;

    @BeforeEach
    void seConnecter() {
        idUtilisateur = utilisateurRepository
                .save(new Utilisateur("alice@exemple.fr", "empreinte"))
                .getId();
        given(utilisateurService.getIdUtilisateurConnecte()).willReturn(idUtilisateur);
    }

    @AfterEach
    void nettoyer() {
        // Pas de rollback automatique sans transaction de test ; les mouvements sont supprimés en cascade
        utilisateurRepository.deleteAll();
    }

    @Nested
    class Accepte {

        @Test
        void depense_changee_en_entree() {
            // Given
            Long id = mouvementRepository
                    .save(new Mouvement(
                            idUtilisateur,
                            "Loyer",
                            new BigDecimal("650.00"),
                            Sens.DEPENSE,
                            Recurrence.FIXE,
                            Categorie.BESOIN,
                            LocalDate.of(2026, 12, 5),
                            null))
                    .getId();

            // When
            mouvementService.updateMouvement(
                    id,
                    new MouvementRequest(
                            "Prime",
                            new BigDecimal("300.00"),
                            Sens.ENTREE,
                            Recurrence.PONCTUEL,
                            null,
                            LocalDate.of(2026, 12, 20),
                            null));

            // Then : hors transaction, findById relit la base et non le cache d'Hibernate
            Mouvement relu = mouvementRepository.findById(id).orElseThrow();
            assertThat(MouvementResponse.from(relu))
                    .isEqualTo(new MouvementResponse(
                            id,
                            "Prime",
                            new BigDecimal("300.00"),
                            Sens.ENTREE,
                            Recurrence.PONCTUEL,
                            null,
                            LocalDate.of(2026, 12, 20),
                            null));
        }

        @Test
        void date_fin_ajoutee_puis_effacee() {
            LocalDate dateFin = LocalDate.of(2026, 12, 31);
            Long id = mouvementRepository
                    .save(new Mouvement(
                            idUtilisateur,
                            "Loyer",
                            new BigDecimal("650.00"),
                            Sens.DEPENSE,
                            Recurrence.FIXE,
                            Categorie.BESOIN,
                            LocalDate.of(2026, 12, 5),
                            null))
                    .getId();

            mouvementService.updateMouvement(id, loyer(dateFin));
            assertThat(mouvementRepository.findById(id).orElseThrow().getDateFin())
                    .isEqualTo(dateFin);

            mouvementService.updateMouvement(id, loyer(null));
            assertThat(mouvementRepository.findById(id).orElseThrow().getDateFin())
                    .isNull();
        }
    }

    private MouvementRequest loyer(LocalDate dateFin) {
        return new MouvementRequest(
                "Loyer",
                new BigDecimal("650.00"),
                Sens.DEPENSE,
                Recurrence.FIXE,
                Categorie.BESOIN,
                LocalDate.of(2026, 12, 5),
                dateFin);
    }
}

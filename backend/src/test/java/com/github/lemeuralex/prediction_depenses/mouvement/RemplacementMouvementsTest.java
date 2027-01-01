package com.github.lemeuralex.prediction_depenses.mouvement;

import static com.github.lemeuralex.prediction_depenses.UtilisateurEnBase.createUtilisateur;
import static com.github.lemeuralex.prediction_depenses.UtilisateurEnBase.deleteUtilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Sans transaction de test : sinon, l'annulation en cas d'échec ne serait pas celle du service. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, MouvementService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class RemplacementMouvementsTest {

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private MouvementService mouvementService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private UtilisateurService utilisateurService;

    private Long idAlice;
    private Long idBob;

    @BeforeEach
    void preparer() {
        idAlice = createUtilisateur(jdbcTemplate, "alice@exemple.fr");
        idBob = createUtilisateur(jdbcTemplate, "bob@exemple.fr");
        mouvementService.remplacerMouvements(idAlice, List.of(depense("Ancien", "10.00")));
        mouvementService.remplacerMouvements(idBob, List.of(depense("Loyer de Bob", "650.00")));
    }

    @AfterEach
    void nettoyer() {
        // Pas de rollback automatique sans transaction de test ; les mouvements sont supprimés en cascade
        deleteUtilisateur(jdbcTemplate, idAlice);
        deleteUtilisateur(jdbcTemplate, idBob);
    }

    @Nested
    class Accepte {

        @Test
        void anciens_mouvements_remplaces_sans_toucher_autre_utilisateur() {
            mouvementService.remplacerMouvements(
                    idAlice, List.of(depense("Courses", "290.00"), depense("Loisirs", "380.00")));

            assertThat(libelles(idAlice)).containsExactlyInAnyOrder("Courses", "Loisirs");
            assertThat(libelles(idBob)).containsExactly("Loyer de Bob");
        }
    }

    @Nested
    class Refuse {

        @Test
        void montant_nul_en_conservant_anciens_mouvements() {
            // Le premier mouvement est valide : son enregistrement doit aussi être annulé
            List<MouvementRequest> requests = List.of(depense("Courses", "290.00"), depense("Loisirs", "0.00"));

            assertThatThrownBy(() -> mouvementService.remplacerMouvements(idAlice, requests))
                    .isInstanceOf(DataIntegrityViolationException.class);

            assertThat(libelles(idAlice)).containsExactly("Ancien");
        }
    }

    private List<String> libelles(Long idUtilisateur) {
        return mouvementRepository.findByUtilisateurId(idUtilisateur).stream()
                .map(Mouvement::getLibelle)
                .toList();
    }

    private static MouvementRequest depense(String libelle, String montant) {
        return new MouvementRequest(
                libelle,
                new BigDecimal(montant),
                Sens.DEPENSE,
                Recurrence.PONCTUEL,
                Categorie.BESOIN,
                LocalDate.of(2026, 12, 5),
                null);
    }
}

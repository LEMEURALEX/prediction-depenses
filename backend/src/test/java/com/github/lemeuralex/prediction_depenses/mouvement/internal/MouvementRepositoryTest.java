package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import static com.github.lemeuralex.prediction_depenses.UtilisateurEnBase.createUtilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.lemeuralex.prediction_depenses.TestcontainersConfiguration;
import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class MouvementRepositoryTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 15);

    @Autowired
    private MouvementRepository mouvementRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long idUtilisateur;

    @BeforeEach
    void preparer() {
        idUtilisateur = createUtilisateur(jdbcTemplate, "alice@exemple.fr");
    }

    @Nested
    class Accepte {

        @Test
        void mouvement_complet() {
            // Given
            Mouvement mouvement = createMouvement("100.50", Sens.DEPENSE, Recurrence.PONCTUEL, Categorie.BESOIN);

            // When
            Mouvement relu = enregistrerEtRelire(mouvement);

            // Then
            assertThat(relu.getId()).isNotNull();
            assertThat(relu.getUtilisateurId()).isEqualTo(idUtilisateur);
            assertThat(relu.getLibelle()).isEqualTo("Courses");
            assertThat(relu.getMontant()).isEqualByComparingTo("100.50");
            assertThat(relu.getSens()).isEqualTo(Sens.DEPENSE);
            assertThat(relu.getRecurrence()).isEqualTo(Recurrence.PONCTUEL);
            assertThat(relu.getCategorie()).isEqualTo(Categorie.BESOIN);
            assertThat(relu.getDateMouvement()).isEqualTo(DATE);
        }

        @ParameterizedTest
        @EnumSource(Recurrence.class)
        void recurrence_valide(Recurrence recurrence) {
            Mouvement mouvement = createMouvement("100.50", Sens.DEPENSE, recurrence, Categorie.BESOIN);

            assertThat(enregistrerEtRelire(mouvement).getRecurrence()).isEqualTo(recurrence);
        }

        @ParameterizedTest
        @EnumSource(Sens.class)
        void sens_valide(Sens sens) {
            // Catégorie obligatoire pour une dépense, interdite pour une entrée
            Categorie categorie = sens == Sens.DEPENSE ? Categorie.BESOIN : null;
            Mouvement mouvement = createMouvement("100.50", sens, Recurrence.FIXE, categorie);

            assertThat(enregistrerEtRelire(mouvement).getSens()).isEqualTo(sens);
        }

        @ParameterizedTest
        @EnumSource(Categorie.class)
        void categorie_valide(Categorie categorie) {
            Mouvement mouvement = createMouvement("100.50", Sens.DEPENSE, Recurrence.FIXE, categorie);

            assertThat(enregistrerEtRelire(mouvement).getCategorie()).isEqualTo(categorie);
        }

        @Test
        void fixe_avec_date_fin() {
            LocalDate dateFin = LocalDate.of(2026, 6, 30);
            Mouvement mouvement = createMouvementAvecDateFin(Recurrence.FIXE, dateFin);

            assertThat(enregistrerEtRelire(mouvement).getDateFin()).isEqualTo(dateFin);
        }

        @Test
        void date_fin_egale_a_date_mouvement() {
            Mouvement mouvement = createMouvementAvecDateFin(Recurrence.FIXE, DATE);

            assertThat(enregistrerEtRelire(mouvement).getDateFin()).isEqualTo(DATE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01-01", "2100-12-31"})
        void date_mouvement_limite(LocalDate date) {
            Mouvement mouvement = createMouvementDate(date, null);

            assertThat(enregistrerEtRelire(mouvement).getDateMouvement()).isEqualTo(date);
        }

        @ParameterizedTest
        @ValueSource(strings = {"2000-01-01", "2100-12-31"})
        void date_fin_limite(LocalDate date) {
            Mouvement mouvement = createMouvementDate(LocalDate.of(2000, 1, 1), date);

            assertThat(enregistrerEtRelire(mouvement).getDateFin()).isEqualTo(date);
        }
    }

    @Nested
    class Refuse {

        @ParameterizedTest
        @ValueSource(strings = {"1999-12-31", "2101-01-01"})
        void date_mouvement_hors_plage(LocalDate date) {
            Mouvement mouvement = createMouvementDate(date, null);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("check_date_mouvement_plage");
        }

        @Test
        void date_fin_lendemain_de_limite() {
            Mouvement mouvement = createMouvementDate(DATE, LocalDate.of(2101, 1, 1));

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("check_date_fin_plage");
        }

        @Test
        void date_fin_veille_de_limite() {
            // Date de mouvement hors plage aussi, sinon check_date_fin_non_anterieure refuserait la ligne.
            // PostgreSQL vérifie les CHECK par ordre alphabétique : celui de la date de fin passe en premier
            LocalDate veille = LocalDate.of(1999, 12, 31);
            Mouvement mouvement = createMouvementDate(veille, veille);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("check_date_fin_plage");
        }

        @Test
        void utilisateur_absent() {
            Mouvement mouvement = createMouvementDe(null);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("utilisateur_id");
        }

        @Test
        void utilisateur_inconnu() {
            // Les ids générés commencent à 1
            Mouvement mouvement = createMouvementDe(0L);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("fk_mouvement_utilisateur");
        }

        @Test
        void sens_absent() {
            Mouvement mouvement = createMouvement("100.50", null, Recurrence.FIXE, Categorie.BESOIN);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void recurrence_absente() {
            Mouvement mouvement = createMouvement("100.50", Sens.DEPENSE, null, Categorie.BESOIN);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void depense_sans_categorie() {
            Mouvement mouvement = createMouvement("100.50", Sens.DEPENSE, Recurrence.FIXE, null);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void entree_avec_categorie() {
            // Une entrée ne doit pas avoir de catégorie
            Mouvement mouvement = createMouvement("100.50", Sens.ENTREE, Recurrence.FIXE, Categorie.BESOIN);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void montant_negatif(CapturedOutput logs) {
            Mouvement mouvement = createMouvement("-10", Sens.DEPENSE, Recurrence.PONCTUEL, Categorie.BESOIN);

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    // Le message contient bien la ligne : son absence des logs vient de la configuration
                    .hasMessageContaining("Failing row contains");

            assertThat(logs).doesNotContain("Failing row contains");
        }

        @Test
        void ponctuel_avec_date_fin() {
            Mouvement mouvement = createMouvementAvecDateFin(Recurrence.PONCTUEL, LocalDate.of(2026, 6, 30));

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("check_date_fin_fixe");
        }

        @Test
        void date_fin_veille_de_date_mouvement() {
            Mouvement mouvement = createMouvementAvecDateFin(Recurrence.FIXE, LocalDate.of(2026, 1, 14));

            assertThatThrownBy(() -> mouvementRepository.saveAndFlush(mouvement))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("check_date_fin_non_anterieure");
        }
    }

    private Mouvement createMouvement(String montant, Sens sens, Recurrence recurrence, Categorie categorie) {
        return new Mouvement(
                idUtilisateur, "Courses", new BigDecimal(montant), sens, recurrence, categorie, DATE, null);
    }

    private Mouvement createMouvementAvecDateFin(Recurrence recurrence, LocalDate dateFin) {
        return createMouvementDate(recurrence, DATE, dateFin);
    }

    private Mouvement createMouvementDate(LocalDate dateMouvement, LocalDate dateFin) {
        return createMouvementDate(Recurrence.FIXE, dateMouvement, dateFin);
    }

    private Mouvement createMouvementDate(Recurrence recurrence, LocalDate dateMouvement, LocalDate dateFin) {
        return new Mouvement(
                idUtilisateur,
                "Courses",
                new BigDecimal("100.50"),
                Sens.DEPENSE,
                recurrence,
                Categorie.BESOIN,
                dateMouvement,
                dateFin);
    }

    private static Mouvement createMouvementDe(Long idUtilisateur) {
        return new Mouvement(
                idUtilisateur,
                "Courses",
                new BigDecimal("100.50"),
                Sens.DEPENSE,
                Recurrence.FIXE,
                Categorie.BESOIN,
                DATE,
                null);
    }

    private Mouvement enregistrerEtRelire(Mouvement mouvement) {
        Long id = mouvementRepository.saveAndFlush(mouvement).getId();
        // Vide le cache d'Hibernate : sans ça, findById renvoie l'objet en mémoire sans lire la base
        entityManager.clear();
        return mouvementRepository.findById(id).orElseThrow();
    }
}

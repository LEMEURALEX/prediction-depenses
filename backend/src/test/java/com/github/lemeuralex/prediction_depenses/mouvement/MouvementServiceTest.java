package com.github.lemeuralex.prediction_depenses.mouvement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MouvementServiceTest {

    private static final Long ID_UTILISATEUR = 7L;
    private static final MouvementRequest MODIFICATION = new MouvementRequest(
            "Prime",
            new BigDecimal("300.00"),
            Sens.ENTREE,
            Recurrence.PONCTUEL,
            null,
            LocalDate.of(2026, 12, 20),
            null);
    private static final LocalDate DATE_FIN = LocalDate.of(2027, 6, 30);
    private static final MouvementRequest AVEC_DATE_FIN = new MouvementRequest(
            "Loyer",
            new BigDecimal("650.00"),
            Sens.DEPENSE,
            Recurrence.FIXE,
            Categorie.BESOIN,
            LocalDate.of(2026, 12, 5),
            DATE_FIN);

    private final MouvementRepository repository = mock(MouvementRepository.class);
    private final UtilisateurService utilisateurService = mock(UtilisateurService.class);
    private final MouvementService service = new MouvementService(repository, utilisateurService);
    private final Mouvement mouvement = new Mouvement(
            ID_UTILISATEUR,
            "Loyer",
            new BigDecimal("650.00"),
            Sens.DEPENSE,
            Recurrence.FIXE,
            Categorie.BESOIN,
            LocalDate.of(2026, 12, 5),
            null);

    @BeforeEach
    void seConnecter() {
        given(utilisateurService.getIdUtilisateurConnecte()).willReturn(ID_UTILISATEUR);
    }

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void mouvement_valide() {
                MouvementResponse response = service.createMouvement(new MouvementRequest(
                        "Loyer",
                        new BigDecimal("650.00"),
                        Sens.DEPENSE,
                        Recurrence.FIXE,
                        Categorie.BESOIN,
                        LocalDate.of(2026, 12, 5),
                        null));

                ArgumentCaptor<Mouvement> enregistre = ArgumentCaptor.forClass(Mouvement.class);
                verify(repository).save(enregistre.capture());
                assertThat(enregistre.getValue().getUtilisateurId()).isEqualTo(ID_UTILISATEUR);
                assertThat(MouvementResponse.from(enregistre.getValue())).isEqualTo(MouvementResponse.from(mouvement));
                assertThat(response).isEqualTo(MouvementResponse.from(mouvement));
            }

            @Test
            void fixe_avec_date_fin() {
                MouvementResponse response = service.createMouvement(AVEC_DATE_FIN);

                ArgumentCaptor<Mouvement> enregistre = ArgumentCaptor.forClass(Mouvement.class);
                verify(repository).save(enregistre.capture());
                assertThat(enregistre.getValue().getDateFin()).isEqualTo(DATE_FIN);
                assertThat(response.dateFin()).isEqualTo(DATE_FIN);
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void mouvements_de_l_utilisateur_connecte() {
                given(repository.findByUtilisateurId(ID_UTILISATEUR)).willReturn(List.of(mouvement));

                assertThat(service.getAllMouvements()).containsExactly(MouvementResponse.from(mouvement));
            }

            @Test
            void mois_du_premier_au_dernier_jour() {
                given(repository.findByPeriode(ID_UTILISATEUR, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                        .willReturn(List.of(mouvement));

                assertThat(service.findMouvementsByMois(YearMonth.of(2026, 12)))
                        .containsExactly(MouvementResponse.from(mouvement));
            }

            @Test
            void id_connu() {
                given(repository.findByIdAndUtilisateurId(1L, ID_UTILISATEUR)).willReturn(Optional.of(mouvement));

                assertThat(service.findMouvementById(1L)).isEqualTo(MouvementResponse.from(mouvement));
            }
        }

        @Nested
        class Refuse {

            @Test
            void id_inconnu() {
                given(repository.findByIdAndUtilisateurId(42L, ID_UTILISATEUR)).willReturn(Optional.empty());

                assertThatThrownBy(() -> service.findMouvementById(42L))
                        .isInstanceOf(MouvementIntrouvableException.class);
            }
        }
    }

    @Nested
    class Update {

        @Nested
        class Accepte {

            @Test
            void id_connu_sans_appel_a_save() {
                given(repository.findByIdAndUtilisateurId(1L, ID_UTILISATEUR)).willReturn(Optional.of(mouvement));

                MouvementResponse response = service.updateMouvement(1L, MODIFICATION);

                assertThat(response)
                        .isEqualTo(new MouvementResponse(
                                null,
                                "Prime",
                                new BigDecimal("300.00"),
                                Sens.ENTREE,
                                Recurrence.PONCTUEL,
                                null,
                                LocalDate.of(2026, 12, 20),
                                null));
                assertThat(MouvementResponse.from(mouvement)).isEqualTo(response);
                verify(repository, never()).save(any());
            }

            @Test
            void fixe_avec_date_fin() {
                given(repository.findByIdAndUtilisateurId(1L, ID_UTILISATEUR)).willReturn(Optional.of(mouvement));

                MouvementResponse response = service.updateMouvement(1L, AVEC_DATE_FIN);

                assertThat(mouvement.getDateFin()).isEqualTo(DATE_FIN);
                assertThat(response.dateFin()).isEqualTo(DATE_FIN);
            }
        }

        @Nested
        class Refuse {

            @Test
            void id_inconnu() {
                given(repository.findByIdAndUtilisateurId(42L, ID_UTILISATEUR)).willReturn(Optional.empty());

                assertThatThrownBy(() -> service.updateMouvement(42L, MODIFICATION))
                        .isInstanceOf(MouvementIntrouvableException.class);
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void id_connu() {
                given(repository.findByIdAndUtilisateurId(1L, ID_UTILISATEUR)).willReturn(Optional.of(mouvement));

                service.deleteMouvement(1L);

                verify(repository).delete(mouvement);
            }
        }

        @Nested
        class Refuse {

            @Test
            void id_inconnu() {
                given(repository.findByIdAndUtilisateurId(42L, ID_UTILISATEUR)).willReturn(Optional.empty());

                assertThatThrownBy(() -> service.deleteMouvement(42L))
                        .isInstanceOf(MouvementIntrouvableException.class);
                verify(repository, never()).delete(any());
            }
        }
    }
}

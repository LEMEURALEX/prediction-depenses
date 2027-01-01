package com.github.lemeuralex.prediction_depenses.utilisateur;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

class UtilisateurServiceTest {

    private static final String EMAIL = "alice@exemple.fr";
    private static final String EMAIL_DEMONSTRATION = "demonstration@prediction-depenses.invalid";
    private static final String MOT_DE_PASSE = "correct cheval pile";
    private static final Instant MAINTENANT = Instant.parse("2026-12-30T10:00:00Z");
    private static final Instant FIN_BLOCAGE = Instant.parse("2026-12-30T10:15:00Z");

    private final UtilisateurRepository repository = mock(UtilisateurRepository.class);
    // Coût minimal : l'empreinte reste réelle, sans ralentir le test
    private final PasswordEncoder passwordEncoder = spy(new BCryptPasswordEncoder(4));
    private final UtilisateurService service = createService(false);
    private final UtilisateurService serviceAvecDemonstration = createService(true);

    @AfterEach
    void viderContexte() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class Create {

        @Nested
        class Accepte {

            @Test
            void utilisateur_valide_avec_empreinte() {
                UtilisateurResponse response =
                        service.createUtilisateur(new UtilisateurRequest("Alice@exemple.fr", MOT_DE_PASSE));

                ArgumentCaptor<Utilisateur> enregistre = ArgumentCaptor.forClass(Utilisateur.class);
                verify(repository).save(enregistre.capture());
                assertThat(enregistre.getValue().getEmail()).isEqualTo(EMAIL);
                assertThat(enregistre.getValue().getMotDePasse()).isNotEqualTo(MOT_DE_PASSE);
                assertThat(passwordEncoder.matches(
                                MOT_DE_PASSE, enregistre.getValue().getMotDePasse()))
                        .isTrue();
                assertThat(response).isEqualTo(new UtilisateurResponse(EMAIL));
            }

            @Test
            void compte_demonstration_absent() {
                given(repository.save(any())).willAnswer(appel -> avecId(appel.getArgument(0)));

                assertThat(serviceAvecDemonstration.preparerCompteDemonstration())
                        .isEqualTo(7L);

                ArgumentCaptor<Utilisateur> enregistre = ArgumentCaptor.forClass(Utilisateur.class);
                verify(repository).save(enregistre.capture());
                assertThat(enregistre.getValue().getEmail()).isEqualTo(EMAIL_DEMONSTRATION);
                assertThat(enregistre.getValue().getMotDePasse()).startsWith("$2a$");
            }
        }
    }

    @Nested
    class Update {

        @Nested
        class Accepte {

            @Test
            void compte_demonstration_avec_nouveau_mot_de_passe_a_chaque_preparation() {
                Utilisateur compte = enregistrerCompteDemonstration();
                clearInvocations(passwordEncoder);

                assertThat(serviceAvecDemonstration.preparerCompteDemonstration())
                        .isEqualTo(7L);
                assertThat(serviceAvecDemonstration.preparerCompteDemonstration())
                        .isEqualTo(7L);

                ArgumentCaptor<String> motsDePasse = ArgumentCaptor.forClass(String.class);
                verify(passwordEncoder, times(2)).encode(motsDePasse.capture());
                assertThat(motsDePasse.getAllValues())
                        .doesNotHaveDuplicates()
                        .allSatisfy(motDePasse -> assertThat(Base64.getDecoder().decode(motDePasse))
                                .hasSize(32));
                assertThat(passwordEncoder.matches(motsDePasse.getAllValues().getLast(), compte.getMotDePasse()))
                        .isTrue();
                verify(repository, never()).save(any());
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void identifiants_valides() {
                enregistrerAlice();
                given(repository.reinitialiserEssais(7L, MAINTENANT)).willReturn(1);

                assertThat(service.authentifier(new ConnexionRequest("Alice@exemple.fr", MOT_DE_PASSE)))
                        .isEqualTo(7L);
            }

            @Test
            void id_lu_dans_jeton() {
                seConnecter("7");

                assertThat(service.getIdUtilisateurConnecte()).isEqualTo(7L);
            }

            @Test
            void compte_existant() {
                given(repository.existsById(7L)).willReturn(true);

                assertThatCode(() -> service.verifierCompteExistant(7L)).doesNotThrowAnyException();
            }

            @Test
            void id_compte_demonstration_sans_bcrypt() {
                enregistrerCompteDemonstration();
                clearInvocations(passwordEncoder);

                assertThatCode(serviceAvecDemonstration::verifierDemonstrationActive)
                        .doesNotThrowAnyException();
                assertThat(serviceAvecDemonstration.getIdCompteDemonstration()).isEqualTo(7L);

                verifyNoInteractions(passwordEncoder);
            }

            @Test
            void utilisateur_connecte() {
                Utilisateur alice = alice();
                given(repository.findById(7L)).willReturn(Optional.of(alice));
                seConnecter("7");

                assertThat(service.getUtilisateurConnecte()).isEqualTo(new UtilisateurResponse(EMAIL));
            }
        }

        @Nested
        class Refuse {

            @Test
            void mauvais_mot_de_passe() {
                enregistrerAlice();

                verifierRefus(EMAIL, "mauvais cheval pile");
                verify(repository).enregistrerEchec(EMAIL, MAINTENANT, FIN_BLOCAGE);
            }

            @Test
            void email_inconnu_avec_comparaison_bcrypt() {
                verifierRefus("bob@exemple.fr", MOT_DE_PASSE);

                // Sans cette comparaison, une réponse plus rapide révélerait que l'email est inconnu
                verify(passwordEncoder).matches(eq(MOT_DE_PASSE), startsWith("$2a$"));
            }

            @Test
            void compte_bloque_malgre_mot_de_passe_correct() {
                enregistrerAlice();
                given(repository.reinitialiserEssais(7L, MAINTENANT)).willReturn(0);

                verifierRefus(EMAIL, MOT_DE_PASSE);
                // Même durée de réponse que pour un compte non bloqué
                verify(passwordEncoder).matches(eq(MOT_DE_PASSE), startsWith("$2a$"));
            }

            @Test
            void email_inconnu_avec_mot_de_passe_factice() {
                verifierRefus("bob@exemple.fr", "mot de passe factice");
            }

            @Test
            void demonstration_inactive() {
                enregistrerCompteDemonstration();

                assertThatThrownBy(service::verifierDemonstrationActive)
                        .isInstanceOf(DemonstrationIndisponibleException.class);
                assertThatThrownBy(service::getIdCompteDemonstration)
                        .isInstanceOf(DemonstrationIndisponibleException.class);
            }

            @Test
            void compte_demonstration_absent() {
                assertThatThrownBy(serviceAvecDemonstration::getIdCompteDemonstration)
                        .isInstanceOf(DemonstrationIndisponibleException.class);
            }

            @Test
            void contexte_vide() {
                assertThatThrownBy(service::getIdUtilisateurConnecte)
                        .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
            }

            @Test
            void compte_supprime() {
                assertThatThrownBy(() -> service.verifierCompteExistant(7L))
                        .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
            }

            @Test
            void requete_anonyme() {
                SecurityContextHolder.getContext()
                        .setAuthentication(new AnonymousAuthenticationToken(
                                "cle", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

                assertThatThrownBy(service::getIdUtilisateurConnecte)
                        .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
            }

            @Test
            void utilisateur_absent_en_base() {
                seConnecter("7");

                assertThatThrownBy(service::getUtilisateurConnecte)
                        .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
            }
        }
    }

    @Nested
    class Delete {

        @Nested
        class Accepte {

            @Test
            void mot_de_passe_correct() {
                connecterAlice();
                given(repository.deleteUtilisateurById(7L, MAINTENANT)).willReturn(1);

                service.deleteUtilisateurConnecte(new SuppressionCompteRequest(MOT_DE_PASSE));

                verify(repository).deleteUtilisateurById(7L, MAINTENANT);
            }
        }

        @Nested
        class Refuse {

            @Test
            void mauvais_mot_de_passe() {
                connecterAlice();

                assertThatThrownBy(() ->
                                service.deleteUtilisateurConnecte(new SuppressionCompteRequest("mauvais cheval pile")))
                        .isInstanceOf(AccessDeniedException.class);
                verify(repository).enregistrerEchec(EMAIL, MAINTENANT, FIN_BLOCAGE);
                verify(repository, never()).deleteUtilisateurById(any(), any());
            }

            @Test
            void utilisateur_absent_en_base() {
                seConnecter("7");

                verifierCompteIndisponible();
                verify(repository, never()).deleteUtilisateurById(any(), any());
            }

            @Test
            void compte_bloque_malgre_mot_de_passe_correct() {
                connecterAlice();
                given(repository.deleteUtilisateurById(7L, MAINTENANT)).willReturn(0);
                given(repository.existsById(7L)).willReturn(true);

                assertThatThrownBy(() -> service.deleteUtilisateurConnecte(new SuppressionCompteRequest(MOT_DE_PASSE)))
                        .isInstanceOf(AccessDeniedException.class);
            }

            @Test
            void utilisateur_supprime_par_requete_simultanee() {
                connecterAlice();
                given(repository.deleteUtilisateurById(7L, MAINTENANT)).willReturn(0);
                given(repository.existsById(7L)).willReturn(false);

                verifierCompteIndisponible();
            }
        }

        private void connecterAlice() {
            Utilisateur alice = alice();
            given(repository.findById(7L)).willReturn(Optional.of(alice));
            seConnecter("7");
        }

        private void verifierCompteIndisponible() {
            assertThatThrownBy(() -> service.deleteUtilisateurConnecte(new SuppressionCompteRequest(MOT_DE_PASSE)))
                    .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        }
    }

    private UtilisateurService createService(boolean demonstrationActive) {
        return new UtilisateurService(
                repository, passwordEncoder, Clock.fixed(MAINTENANT, ZoneOffset.UTC), demonstrationActive);
    }

    private static void seConnecter(String sujet) {
        Jwt jeton = Jwt.withTokenValue("jeton")
                .header("alg", "HS256")
                .subject(sujet)
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton));
    }

    private void enregistrerAlice() {
        Utilisateur alice = alice();
        given(repository.findByEmail(EMAIL)).willReturn(Optional.of(alice));
    }

    private Utilisateur alice() {
        return avecId(new Utilisateur(EMAIL, passwordEncoder.encode(MOT_DE_PASSE)));
    }

    private Utilisateur enregistrerCompteDemonstration() {
        Utilisateur compte = avecId(new Utilisateur(EMAIL_DEMONSTRATION, "ancienne empreinte"));
        given(repository.findByEmail(EMAIL_DEMONSTRATION)).willReturn(Optional.of(compte));
        return compte;
    }

    /** Id normalement généré par la base. */
    private static Utilisateur avecId(Utilisateur utilisateur) {
        ReflectionTestUtils.setField(utilisateur, "id", 7L);
        return utilisateur;
    }

    private void verifierRefus(String email, String motDePasse) {
        assertThatThrownBy(() -> service.authentifier(new ConnexionRequest(email, motDePasse)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Identifiants invalides");
    }
}

package com.github.lemeuralex.prediction_depenses.utilisateur;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
    private static final String MOT_DE_PASSE = "correct cheval pile";

    private final UtilisateurRepository repository = mock(UtilisateurRepository.class);
    // Coût minimal : l'empreinte reste réelle, sans ralentir le test
    private final PasswordEncoder passwordEncoder = spy(new BCryptPasswordEncoder(4));
    private final UtilisateurService service = new UtilisateurService(repository, passwordEncoder);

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
        }
    }

    @Nested
    class Authenticate {

        @Nested
        class Accepte {

            @Test
            void identifiants_valides() {
                enregistrerAlice();

                assertThat(service.authenticate(new ConnexionRequest("Alice@exemple.fr", MOT_DE_PASSE)))
                        .isEqualTo(7L);
            }
        }

        @Nested
        class Refuse {

            @Test
            void mauvais_mot_de_passe() {
                enregistrerAlice();

                verifierRefus(EMAIL, "mauvais cheval pile");
            }

            @Test
            void email_inconnu_avec_comparaison_bcrypt() {
                verifierRefus("bob@exemple.fr", MOT_DE_PASSE);

                // Sans cette comparaison, une réponse plus rapide révélerait que l'email est inconnu
                verify(passwordEncoder).matches(eq(MOT_DE_PASSE), startsWith("$2a$"));
            }

            @Test
            void email_inconnu_avec_mot_de_passe_factice() {
                verifierRefus("bob@exemple.fr", "mot de passe factice");
            }
        }
    }

    @Nested
    class Read {

        @Nested
        class Accepte {

            @Test
            void id_du_jeton() {
                seConnecter("7");

                assertThat(service.getIdUtilisateurConnecte()).isEqualTo(7L);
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
            void contexte_vide() {
                assertThatThrownBy(service::getIdUtilisateurConnecte)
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
            void utilisateur_absent_de_la_base() {
                seConnecter("7");

                assertThatThrownBy(service::getUtilisateurConnecte)
                        .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
            }
        }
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
        Utilisateur alice = new Utilisateur(EMAIL, passwordEncoder.encode(MOT_DE_PASSE));
        // Id normalement généré par la base
        ReflectionTestUtils.setField(alice, "id", 7L);
        return alice;
    }

    private void verifierRefus(String email, String motDePasse) {
        assertThatThrownBy(() -> service.authenticate(new ConnexionRequest(email, motDePasse)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Identifiants invalides");
    }
}

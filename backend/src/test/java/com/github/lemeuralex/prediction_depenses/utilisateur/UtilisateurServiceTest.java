package com.github.lemeuralex.prediction_depenses.utilisateur;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UtilisateurServiceTest {

    private static final String MOT_DE_PASSE = "correct cheval pile";

    private final UtilisateurRepository repository = mock(UtilisateurRepository.class);
    // Coût minimal : l'empreinte reste réelle, sans ralentir le test
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final UtilisateurService service = new UtilisateurService(repository, passwordEncoder);

    @Nested
    class Accepte {

        @Test
        void utilisateur_valide_avec_empreinte() {
            UtilisateurResponse response =
                    service.createUtilisateur(new UtilisateurRequest("Alice@exemple.fr", MOT_DE_PASSE));

            ArgumentCaptor<Utilisateur> enregistre = ArgumentCaptor.forClass(Utilisateur.class);
            verify(repository).save(enregistre.capture());
            assertThat(enregistre.getValue().getEmail()).isEqualTo("alice@exemple.fr");
            assertThat(enregistre.getValue().getMotDePasse()).isNotEqualTo(MOT_DE_PASSE);
            assertThat(passwordEncoder.matches(
                            MOT_DE_PASSE, enregistre.getValue().getMotDePasse()))
                    .isTrue();
            assertThat(response).isEqualTo(new UtilisateurResponse("alice@exemple.fr"));
        }
    }
}

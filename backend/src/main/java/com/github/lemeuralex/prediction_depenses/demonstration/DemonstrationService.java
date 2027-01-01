package com.github.lemeuralex.prediction_depenses.demonstration;

import com.github.lemeuralex.prediction_depenses.demonstration.internal.CalculExemples;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DemonstrationService {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private final UtilisateurService utilisateurService;
    private final MouvementService mouvementService;
    private final Clock horloge;

    /** Prépare le compte et remplace tous ses mouvements. Le compte est conservé : les sessions restent ouvertes. */
    @Transactional
    public void remplacerExemples() {
        LocalDate aujourdhui = horloge.instant().atZone(PARIS).toLocalDate();
        Long idCompte = utilisateurService.preparerCompteDemonstration();
        mouvementService.remplacerMouvements(idCompte, CalculExemples.createExemples(aujourdhui));
    }
}

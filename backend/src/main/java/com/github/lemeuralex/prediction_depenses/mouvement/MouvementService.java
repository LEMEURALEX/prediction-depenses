package com.github.lemeuralex.prediction_depenses.mouvement;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Toutes les opérations portent uniquement sur les mouvements de l'utilisateur connecté. */
@Service
@RequiredArgsConstructor
public class MouvementService {

    private final MouvementRepository mouvementRepository;
    private final UtilisateurService utilisateurService;

    @Transactional
    public MouvementResponse createMouvement(MouvementRequest request) {

        Mouvement mouvement = new Mouvement(
                utilisateurService.getIdUtilisateurConnecte(),
                request.libelle(),
                request.montant(),
                request.sens(),
                request.recurrence(),
                request.categorie(),
                request.dateMouvement(),
                request.dateFin());

        mouvementRepository.save(mouvement);

        return MouvementResponse.from(mouvement);
    }

    @Transactional(readOnly = true)
    public List<MouvementResponse> getAllMouvements() {
        return mouvementRepository.findByUtilisateurId(utilisateurService.getIdUtilisateurConnecte()).stream()
                .map(MouvementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MouvementResponse> findMouvementsByMois(YearMonth mois) {
        return mouvementRepository
                .findByPeriode(utilisateurService.getIdUtilisateurConnecte(), mois.atDay(1), mois.atEndOfMonth())
                .stream()
                .map(MouvementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MouvementResponse findMouvementById(Long id) {
        return MouvementResponse.from(getMouvement(id));
    }

    @Transactional
    public MouvementResponse updateMouvement(Long id, MouvementRequest request) {
        Mouvement mouvement = getMouvement(id);

        // Pas de save() : Hibernate enregistre les changements à la fin de la transaction
        mouvement.update(
                request.libelle(),
                request.montant(),
                request.sens(),
                request.recurrence(),
                request.categorie(),
                request.dateMouvement(),
                request.dateFin());

        return MouvementResponse.from(mouvement);
    }

    @Transactional
    public void deleteMouvement(Long id) {
        // deleteById ignore silencieusement un id inconnu
        Mouvement mouvement = getMouvement(id);
        mouvementRepository.delete(mouvement);
    }

    /** Mouvement d'un autre utilisateur : même erreur qu'un id inconnu, pour ne pas révéler qu'il existe. */
    private Mouvement getMouvement(Long id) {
        return mouvementRepository
                .findByIdAndUtilisateurId(id, utilisateurService.getIdUtilisateurConnecte())
                .orElseThrow(() -> new MouvementIntrouvableException(id));
    }
}

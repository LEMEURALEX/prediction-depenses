package com.github.lemeuralex.prediction_depenses.mouvement;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Toutes les opérations portent uniquement sur les mouvements de l'utilisateur connecté, sauf
 * {@link #remplacerMouvements}, appelée sans utilisateur connecté.
 */
@Service
@RequiredArgsConstructor
public class MouvementService {

    private final MouvementRepository mouvementRepository;
    private final UtilisateurService utilisateurService;

    @Transactional
    public MouvementResponse createMouvement(MouvementRequest request) {

        Mouvement mouvement = createEntite(utilisateurService.getIdUtilisateurConnecte(), request);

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

    /**
     * Remplace tous les mouvements d'un utilisateur, ou aucun en cas d'échec.
     *
     * <p>L'id vient de l'appelant : ne jamais y passer une valeur reçue d'une requête HTTP.
     */
    @Transactional
    public void remplacerMouvements(Long idUtilisateur, List<MouvementRequest> requests) {
        mouvementRepository.deleteByUtilisateurId(idUtilisateur);
        mouvementRepository.saveAll(requests.stream()
                .map(request -> createEntite(idUtilisateur, request))
                .toList());
    }

    private static Mouvement createEntite(Long idUtilisateur, MouvementRequest request) {
        return new Mouvement(
                idUtilisateur,
                request.libelle(),
                request.montant(),
                request.sens(),
                request.recurrence(),
                request.categorie(),
                request.dateMouvement(),
                request.dateFin());
    }

    /** Mouvement d'un autre utilisateur : même erreur qu'un id inconnu, pour ne pas révéler qu'il existe. */
    private Mouvement getMouvement(Long id) {
        return mouvementRepository
                .findByIdAndUtilisateurId(id, utilisateurService.getIdUtilisateurConnecte())
                .orElseThrow(() -> new MouvementIntrouvableException(id));
    }
}

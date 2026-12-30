package com.github.lemeuralex.prediction_depenses.mouvement;

import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.lemeuralex.prediction_depenses.mouvement.internal.Mouvement;
import com.github.lemeuralex.prediction_depenses.mouvement.internal.MouvementRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MouvementService {

    private final  MouvementRepository mouvementRepository;

    @Transactional
    public MouvementResponse createMouvement(MouvementRequest request) {

        Mouvement mouvement = new Mouvement(
                request.libelle(),
                request.montant(),
                request.sens(),
                request.recurrence(),
                request.categorie(),
                request.dateMouvement(),
                request.dateFin()
        );

        mouvementRepository.save(mouvement);
        
        return MouvementResponse.from(mouvement);
    }

    @Transactional(readOnly = true)
    public List<MouvementResponse> getAllMouvements() {
        return mouvementRepository.findAll().stream()
                .map(MouvementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MouvementResponse> findMouvementsByMois(YearMonth mois) {
        return mouvementRepository.findByPeriode(mois.atDay(1), mois.atEndOfMonth()).stream()
                .map(MouvementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MouvementResponse findMouvementById(Long id) {
        return mouvementRepository.findById(id)
        .map(MouvementResponse::from)
        .orElseThrow(() -> new MouvementIntrouvableException(id));
    }

    @Transactional
    public MouvementResponse updateMouvement(Long id, MouvementRequest request) {
        Mouvement mouvement = mouvementRepository.findById(id)
                .orElseThrow(() -> new MouvementIntrouvableException(id));

        // Pas de save() : Hibernate enregistre les changements à la fin de la transaction
        mouvement.update(
                request.libelle(),
                request.montant(),
                request.sens(),
                request.recurrence(),
                request.categorie(),
                request.dateMouvement(),
                request.dateFin()
        );

        return MouvementResponse.from(mouvement);
    }

    @Transactional
    public void deleteMouvement(Long id) {
        // deleteById ignore silencieusement un id inconnu
        Mouvement mouvement = mouvementRepository.findById(id)
                .orElseThrow(() -> new MouvementIntrouvableException(id));
        mouvementRepository.delete(mouvement);
    }
}

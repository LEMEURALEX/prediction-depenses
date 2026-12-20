package com.github.lemeuralex.prediction_depenses.mouvement;

import java.time.LocalDate;
import java.util.List;

public class MouvementService {

    MouvementRepository mouvementRepository;

    protected MouvementResponse createMouvement(MouvementRequest request) {

        Mouvement mouvement = new Mouvement(
                request.libelle(),
                request.montant(),
                request.sens(),
                request.recurrence(),
                request.categorie(),
                LocalDate.parse(request.dateMouvement())
        );

        mouvementRepository.saveAndFlush(mouvement);
        
        return MouvementResponse.fromMouvement(mouvement);
    }

    protected List<MouvementResponse> getAllMouvements() {
        return mouvementRepository.findAll().stream()
                .map(MouvementResponse::fromMouvement)
                .toList();
    }

    protected MouvementResponse findMouvementById(Long id) {
        return mouvementRepository.findById(id)
        .map(MouvementResponse::fromMouvement)
        .orElseThrow(() -> new IllegalArgumentException("Mouvement not found"));
    }

    protected void deleteMouvement(Long id) {
        mouvementRepository.deleteById(id);
    }
}

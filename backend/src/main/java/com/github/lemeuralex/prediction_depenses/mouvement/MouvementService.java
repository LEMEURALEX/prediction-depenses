package com.github.lemeuralex.prediction_depenses.mouvement;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
                request.dateMouvement()
        );

        mouvementRepository.save(mouvement);
        
        return MouvementResponse.fromMouvement(mouvement);
    }

    @Transactional(readOnly = true)
    public List<MouvementResponse> getAllMouvements() {
        return mouvementRepository.findAll().stream()
                .map(MouvementResponse::fromMouvement)
                .toList();
    }

    @Transactional(readOnly = true)
    public MouvementResponse findMouvementById(Long id) {
        return mouvementRepository.findById(id)
        .map(MouvementResponse::fromMouvement)
        .orElseThrow(() -> new MouvementIntrouvableException(id));
    }

    @Transactional
    public void deleteMouvement(Long id) {
        // deleteById ignore silencieusement un id inconnu
        Mouvement mouvement = mouvementRepository.findById(id)
                .orElseThrow(() -> new MouvementIntrouvableException(id));
        mouvementRepository.delete(mouvement);
    }
}

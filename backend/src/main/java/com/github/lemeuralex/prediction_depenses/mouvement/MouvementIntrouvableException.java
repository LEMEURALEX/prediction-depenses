package com.github.lemeuralex.prediction_depenses.mouvement;

import com.github.lemeuralex.prediction_depenses.commun.RessourceIntrouvableException;

public class MouvementIntrouvableException extends RessourceIntrouvableException {

    public MouvementIntrouvableException(Long id) {
        super("Mouvement introuvable", "Aucun mouvement avec l'id " + id);
    }
}

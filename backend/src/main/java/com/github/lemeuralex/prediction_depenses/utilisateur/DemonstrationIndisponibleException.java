package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.commun.RessourceIntrouvableException;

/** Démonstration désactivée, ou compte pas encore créé. */
public class DemonstrationIndisponibleException extends RessourceIntrouvableException {

    public DemonstrationIndisponibleException() {
        super("Démonstration indisponible", "La démonstration n'est pas disponible");
    }
}

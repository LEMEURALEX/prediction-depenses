package com.github.lemeuralex.prediction_depenses.commun;

import lombok.Getter;

/** Exception métier de base : chaque fonctionnalité l'étend pour ses propres ressources. */
@Getter
public abstract class RessourceIntrouvableException extends RuntimeException {

    private final String titre;
    private final String detail;

    protected RessourceIntrouvableException(String titre, String detail) {
        super(detail);
        this.titre = titre;
        this.detail = detail;
    }
}

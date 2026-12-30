package com.github.lemeuralex.prediction_depenses.commun;

import java.time.Duration;
import lombok.Getter;

/** Opération refusée temporairement après trop de tentatives. */
@Getter
public class TropDeTentativesException extends RuntimeException {

    private final Duration attente;

    /** @param attente durée avant la prochaine tentative acceptée */
    public TropDeTentativesException(Duration attente) {
        super("Trop de tentatives");
        this.attente = attente;
    }
}

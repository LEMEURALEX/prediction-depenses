package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import com.github.lemeuralex.prediction_depenses.commun.TropDeTentativesException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Limite les essais de mot de passe par email, inscrit ou non : une différence révélerait les emails inscrits.
 *
 * <p>Sans distinction d'adresse IP : qui connaît un email peut donc bloquer ce compte, pendant {@link #DUREE} au plus à
 * chaque fois. Compromis accepté.
 *
 * <p>En mémoire : les compteurs sont propres à une instance de l'application et perdus à son arrêt.
 */
public class LimiteEssais {

    static final int ESSAIS_MAX = 5;
    static final Duration DUREE = Duration.ofMinutes(15);

    /** Borne la mémoire utilisée si des emails sont essayés en masse : au-delà, le plus ancien est oublié, même bloqué. */
    static final int EMAILS_MAX = 10_000;

    private record Essais(int nombre, Instant fin) {}

    private final Clock horloge;

    /** Du plus ancien au plus récent : la durée étant la même pour tous, c'est aussi l'ordre d'expiration. */
    private final Map<String, Essais> essaisParEmail = new LinkedHashMap<>();

    public LimiteEssais(Clock horloge) {
        this.horloge = horloge;
    }

    /**
     * Compte un essai, à appeler avant de vérifier le mot de passe : des requêtes simultanées dépasseraient sinon la
     * limite.
     *
     * @throws TropDeTentativesException si la limite est déjà atteinte
     */
    public synchronized void enregistrerEssai(String email) {
        Instant maintenant = horloge.instant();
        essaisParEmail.values().removeIf(essais -> !essais.fin().isAfter(maintenant));

        Essais precedents = essaisParEmail.get(email);
        if (precedents == null) {
            deletePlusAncienSiPlein();
            essaisParEmail.put(email, new Essais(1, maintenant.plus(DUREE)));
            return;
        }
        if (precedents.nombre() >= ESSAIS_MAX) {
            throw new TropDeTentativesException(Duration.between(maintenant, precedents.fin()));
        }
        essaisParEmail.put(email, new Essais(precedents.nombre() + 1, precedents.fin()));
    }

    /** À appeler après un mot de passe correct. */
    public synchronized void reinitialiser(String email) {
        essaisParEmail.remove(email);
    }

    private void deletePlusAncienSiPlein() {
        if (essaisParEmail.size() >= EMAILS_MAX) {
            essaisParEmail.remove(essaisParEmail.keySet().iterator().next());
        }
    }
}

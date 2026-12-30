package com.github.lemeuralex.prediction_depenses.commun.internal;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Copie d'une exception destinée aux logs : types, traces des appels et causes, sans aucun message.
 *
 * <p>Un message peut contenir des données saisies, et le logger écrit toujours celui de l'exception qu'il reçoit.
 * Les exceptions supprimées ({@code getSuppressed}) ne sont pas copiées.
 */
final class ExceptionSansMessage extends Throwable {

    private ExceptionSansMessage(Throwable origine, Throwable cause) {
        super(origine.getClass().getName(), cause, false, true);
        setStackTrace(origine.getStackTrace());
    }

    static ExceptionSansMessage from(Throwable origine) {
        return copier(origine, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static ExceptionSansMessage copier(Throwable origine, Set<Throwable> dejaCopiees) {
        // Une chaîne de causes peut boucler
        if (origine == null || !dejaCopiees.add(origine)) {
            return null;
        }
        return new ExceptionSansMessage(origine, copier(origine.getCause(), dejaCopiees));
    }
}

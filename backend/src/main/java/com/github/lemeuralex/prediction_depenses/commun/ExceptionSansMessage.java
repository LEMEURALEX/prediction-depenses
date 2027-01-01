package com.github.lemeuralex.prediction_depenses.commun;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Copie d'une exception destinée aux logs : types, traces des appels et causes, sans aucun message.
 *
 * <p>Un message peut contenir des données saisies, et le logger écrit toujours celui de l'exception qu'il reçoit.
 * Les exceptions supprimées ({@code getSuppressed}) ne sont pas copiées.
 */
public final class ExceptionSansMessage extends Throwable {

    private ExceptionSansMessage(Throwable origine, @Nullable Throwable cause) {
        super(origine.getClass().getName(), cause, false, true);
        setStackTrace(origine.getStackTrace());
    }

    public static ExceptionSansMessage from(Throwable origine) {
        Set<Throwable> dejaCopiees = Collections.newSetFromMap(new IdentityHashMap<>());
        dejaCopiees.add(origine);
        return new ExceptionSansMessage(origine, copierCause(origine, dejaCopiees));
    }

    @Nullable
    private static ExceptionSansMessage copierCause(Throwable origine, Set<Throwable> dejaCopiees) {
        Throwable cause = origine.getCause();
        // Une chaîne de causes peut boucler
        if (cause == null || !dejaCopiees.add(cause)) {
            return null;
        }
        return new ExceptionSansMessage(cause, copierCause(cause, dejaCopiees));
    }
}

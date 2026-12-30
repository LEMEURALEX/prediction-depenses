package com.github.lemeuralex.prediction_depenses.commun.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExceptionSansMessageTest {

    @Nested
    class Accepte {

        @Test
        void exception_avec_cause() {
            IllegalStateException cause = new IllegalStateException("secret cause");
            RuntimeException origine = new RuntimeException("secret origine", cause);

            ExceptionSansMessage copie = ExceptionSansMessage.from(origine);

            assertThat(copie).hasMessage("java.lang.RuntimeException");
            assertThat(copie.getStackTrace()).isEqualTo(origine.getStackTrace());
            assertThat(copie.getCause()).hasMessage("java.lang.IllegalStateException");
            assertThat(copie.getCause().getStackTrace()).isEqualTo(cause.getStackTrace());
            assertThat(copie.getCause().getCause()).isNull();
            assertThat(ecrire(copie)).doesNotContain("secret");
        }

        @Test
        void causes_en_boucle() {
            RuntimeException premiere = new RuntimeException("secret");
            IllegalStateException seconde = new IllegalStateException("secret", premiere);
            premiere.initCause(seconde);

            ExceptionSansMessage copie = ExceptionSansMessage.from(premiere);

            assertThat(copie.getCause()).hasMessage("java.lang.IllegalStateException");
            assertThat(copie.getCause().getCause()).isNull();
        }
    }

    private static String ecrire(Throwable exception) {
        StringWriter texte = new StringWriter();
        exception.printStackTrace(new PrintWriter(texte, true));
        return texte.toString();
    }
}

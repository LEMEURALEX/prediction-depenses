package com.github.lemeuralex.prediction_depenses.commun.internal;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Heure injectée, pour que les tests puissent l'avancer sans attendre. */
@Configuration(proxyBeanMethods = false)
class ConfigurationHorloge {

    @Bean
    Clock horloge() {
        return Clock.systemUTC();
    }
}

package com.github.lemeuralex.prediction_depenses.demonstration.internal;

import com.github.lemeuralex.prediction_depenses.commun.ExceptionSansMessage;
import com.github.lemeuralex.prediction_depenses.demonstration.DemonstrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Absente si la démonstration est inactive : aucune tâche n'est alors planifiée. */
@Slf4j
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnBooleanProperty("demonstration.active")
@RequiredArgsConstructor
class PlanificationDemonstration {

    private final DemonstrationService demonstrationService;

    /** Un échec n'arrête pas l'application : les autres comptes restent utilisables. */
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 4 * * *", zone = "Europe/Paris")
    void remplacerExemples() {
        try {
            demonstrationService.remplacerExemples();
        } catch (RuntimeException exception) {
            log.error("Remise à zéro de la démonstration impossible", ExceptionSansMessage.from(exception));
        }
    }
}

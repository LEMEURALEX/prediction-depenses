package com.github.lemeuralex.prediction_depenses;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ArchitectureTest {

    private static final ApplicationModules MODULES = ApplicationModules.of(PredictionDepensesApplication.class);

    @Test
    void dependances_entre_modules_respectees() {
        MODULES.verify();
    }

    /** Écrit la documentation dans target/spring-modulith-docs (non versionnée). */
    @Test
    void generation_documentation() {
        new Documenter(MODULES).writeDocumentation();
    }
}

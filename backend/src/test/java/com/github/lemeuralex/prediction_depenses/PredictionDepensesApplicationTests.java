package com.github.lemeuralex.prediction_depenses;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PredictionDepensesApplicationTests {

    @Test
    void contextLoads() {}
}

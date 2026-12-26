package com.ai;

import com.ai.ml.weka.fraud.e2e.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AppTest {

    @Test
    void contextLoads() {
    }
}

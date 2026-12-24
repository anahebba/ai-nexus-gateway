package com.ainexus.nexusgateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Starts the whole app with a real database.
 * It fails when a setting is missing, a query is wrong, or a table does not match its class.
 */
@SpringBootTest
class AiNexusV2ApplicationTests {

    @Test
    void contextLoads() {
    }

}

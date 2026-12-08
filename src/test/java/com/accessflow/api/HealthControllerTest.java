package com.accessflow.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;

class HealthControllerTest {

    private final HealthController controller = new HealthController();

    @Test
    void healthReturnsApplicationAndUpStatus() {
        Map<String, String> response = controller.health();

        assertEquals("AccessFlow", response.get("application"));
        assertEquals("UP", response.get("status"));
    }
}

package com.accessflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.profiles.active=local",
        "accessflow.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "accessflow.security.jwt.issuer=accessflow-test",
        "accessflow.security.jwt.expiration-seconds=900",
        "accessflow.local-users.requester-password=unit-test-requester-value",
        "accessflow.local-users.approver-password=unit-test-approver-value",
        "accessflow.local-users.fulfiller-password=unit-test-fulfiller-value",
        "accessflow.local-users.admin-password=unit-test-admin-value"
})
class AccessFlowApplicationTests {

    @Test
    void applicationContextLoads() {
        // Verifies that the Spring application context can be created.
    }
}

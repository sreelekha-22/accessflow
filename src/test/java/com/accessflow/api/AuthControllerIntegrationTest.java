package com.accessflow.api;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validCredentialsReturnBearerTokenAndTokenAuthenticatesUser() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "requester",
                                  "password": "unit-test-requester-value"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();

        String response = loginResult.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(response);
        assertTrue(matcher.find(), "Login response should contain an access token");
        String token = matcher.group(1);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("requester"))
                .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));
    }


    @Test
    void secondLocalRequesterUsesRequesterRoleAndFallbackPassword() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "requester2",
                                  "password": "unit-test-requester-value"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String response = loginResult.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(response);
        assertTrue(matcher.find(), "Login response should contain an access token");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + matcher.group(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("requester2"))
                .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "requester",
                                  "password": "not-the-correct-value"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRejectsMissingBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }
}

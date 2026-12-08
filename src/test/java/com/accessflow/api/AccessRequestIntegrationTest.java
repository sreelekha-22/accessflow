package com.accessflow.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
class AccessRequestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void requesterCanSubmitAndRetrieveTheirPersistedRequest() throws Exception {
        String token = loginAndGetToken("requester", "unit-test-requester-value");

        MvcResult created = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetResource": "Finance Portal",
                                  "requestedAccessLevel": "READ_ONLY",
                                  "businessJustification": "Need to review monthly finance reports."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.requesterId").value("requester"))
                .andExpect(jsonPath("$.targetResource").value("Finance Portal"))
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andReturn();

        String response = created.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile(""id"\\s*:\\s*"([^"]+)"").matcher(response);
        org.junit.jupiter.api.Assertions.assertTrue(matcher.find());
        String requestId = matcher.group(1);

        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(requestId))
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        mockMvc.perform(get("/api/v1/requests")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void invalidRequestIsRejected() throws Exception {
        String token = loginAndGetToken("requester", "unit-test-requester-value");

        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetResource": " ",
                                  "requestedAccessLevel": "",
                                  "businessJustification": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requesterCannotReadAnotherUsersRequest() throws Exception {
        String ownerToken = loginAndGetToken("requester", "unit-test-requester-value");
        String otherToken = loginAndGetToken("approver", "unit-test-approver-value");

        MvcResult created = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetResource": "HR Portal",
                                  "requestedAccessLevel": "READ",
                                  "businessJustification": "Need access for assigned HR reporting."
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Matcher matcher = Pattern.compile(""id"\\s*:\\s*"([^"]+)"")
                .matcher(created.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(matcher.find());

        mockMvc.perform(get("/api/v1/requests/" + matcher.group(1))
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonRequesterRoleCannotSubmitRequests() throws Exception {
        String token = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetResource": "Finance Portal",
                                  "requestedAccessLevel": "READ",
                                  "businessJustification": "Review finance reports."
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        Matcher matcher = Pattern.compile(""accessToken"\\s*:\\s*"([^"]+)"")
                .matcher(result.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(matcher.find());
        return matcher.group(1);
    }
}

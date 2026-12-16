package com.accessflow.api;

import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import com.accessflow.requests.AccessRequest;
import com.accessflow.requests.AccessRequestRepository;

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

    @Autowired
    private AccessRequestRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearRequests() {
        jdbcTemplate.update("DELETE FROM access_request_audit");
        repository.deleteAll();
    }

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

        String requestId = extractJsonString(created.getResponse().getContentAsString(), "id");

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
        AccessRequest anotherUsersRequest = repository.save(AccessRequest.submit(
                "different-requester",
                "HR Portal",
                "READ",
                "Need access for assigned HR reporting."));
        String token = loginAndGetToken("requester", "unit-test-requester-value");

        mockMvc.perform(get("/api/v1/requests/" + anotherUsersRequest.getId())
                        .header("Authorization", "Bearer " + token))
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



    @Test
    void approverCanSeePendingQueueButRequesterCannot() throws Exception {
        createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(get("/api/v1/requests/pending-approval")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("PENDING_APPROVAL"));

        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        mockMvc.perform(get("/api/v1/requests/pending-approval")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void approverCanApprovePendingRequest() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedBy").value("approver"))
                .andExpect(jsonPath("$.reviewedAt").exists());

        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void approverCanRejectWithMandatoryReason() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/reject")
                        .header("Authorization", "Bearer " + approverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"Business justification does not explain the access need."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewedBy").value("approver"))
                .andExpect(jsonPath("$.rejectionReason")
                        .value("Business justification does not explain the access need."));
    }

    @Test
    void rejectionWithoutMeaningfulReasonIsRejected() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/reject")
                        .header("Authorization", "Bearer " + approverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"   "}
                                """))
                .andExpect(status().isBadRequest());

        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));
    }

    @Test
    void requesterCannotApproveARequest() throws Exception {
        String requestId = createRequest();
        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestCannotBeDecidedTwice() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/reject")
                        .header("Authorization", "Bearer " + approverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"This decision should not replace approval."}
                                """))
                .andExpect(status().isConflict());
    }


    @Test
    void requesterCanCancelTheirOwnPendingRequestAndAuditIsRecorded() throws Exception {
        String requestId = createRequest();
        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/cancel")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/requests/" + requestId + "/audit")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].action").value("SUBMITTED"))
                .andExpect(jsonPath("$[0].previousStatus").doesNotExist())
                .andExpect(jsonPath("$[1].action").value("CANCELLED"))
                .andExpect(jsonPath("$[1].previousStatus").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$[1].newStatus").value("CANCELLED"))
                .andExpect(jsonPath("$[1].actorId").value("requester"))
                .andExpect(jsonPath("$[1].actorRole").value("REQUESTER"));
    }

    @Test
    void requesterCannotCancelAnotherUsersRequest() throws Exception {
        AccessRequest anotherUsersRequest = repository.save(AccessRequest.submit(
                "different-requester", "HR Portal", "READ", "Need HR reporting access."));
        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");

        mockMvc.perform(post("/api/v1/requests/" + anotherUsersRequest.getId() + "/cancel")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyRequesterRoleCanUseCancellationEndpoint() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/cancel")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void requesterCannotCancelAfterApproval() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isOk());

        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/cancel")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isConflict());
    }

    @Test
    void fulfillerCanSeeApprovedQueueAndFulfillRequestWithAudit() throws Exception {
        String requestId = createRequest();
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isOk());

        String fulfillerToken = loginAndGetToken("fulfiller", "unit-test-fulfiller-value");
        mockMvc.perform(get("/api/v1/requests/fulfillment")
                        .header("Authorization", "Bearer " + fulfillerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/fulfill")
                        .header("Authorization", "Bearer " + fulfillerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULFILLED"))
                .andExpect(jsonPath("$.fulfilledBy").value("fulfiller"))
                .andExpect(jsonPath("$.fulfilledAt").exists());

        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        mockMvc.perform(get("/api/v1/requests/" + requestId + "/audit")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].action").value("SUBMITTED"))
                .andExpect(jsonPath("$[1].action").value("APPROVED"))
                .andExpect(jsonPath("$[1].actorId").value("approver"))
                .andExpect(jsonPath("$[2].action").value("FULFILLED"))
                .andExpect(jsonPath("$[2].previousStatus").value("APPROVED"))
                .andExpect(jsonPath("$[2].newStatus").value("FULFILLED"))
                .andExpect(jsonPath("$[2].actorId").value("fulfiller"))
                .andExpect(jsonPath("$[2].actorRole").value("IT_FULFILLER"));
    }

    @Test
    void onlyFulfillerRoleCanUseFulfillmentEndpoints() throws Exception {
        String requestId = createRequest();
        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");

        mockMvc.perform(get("/api/v1/requests/fulfillment")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/fulfill")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void pendingRequestCannotBeFulfilledAndRepeatedFulfillmentConflicts() throws Exception {
        String requestId = createRequest();
        String fulfillerToken = loginAndGetToken("fulfiller", "unit-test-fulfiller-value");

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/fulfill")
                        .header("Authorization", "Bearer " + fulfillerToken))
                .andExpect(status().isConflict());

        String approverToken = loginAndGetToken("approver", "unit-test-approver-value");
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/fulfill")
                        .header("Authorization", "Bearer " + fulfillerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/fulfill")
                        .header("Authorization", "Bearer " + fulfillerToken))
                .andExpect(status().isConflict());
    }

    @Test
    void requesterCannotReadAnotherUsersAuditHistory() throws Exception {
        AccessRequest anotherUsersRequest = repository.save(AccessRequest.submit(
                "different-requester", "HR Portal", "READ", "Need HR reporting access."));
        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");

        mockMvc.perform(get("/api/v1/requests/" + anotherUsersRequest.getId() + "/audit")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isNotFound());
    }


    @Test
    void concurrentApproveAndRejectAllowOnlyOneStateTransition() throws Exception {
        AccessRequest persisted = repository.saveAndFlush(AccessRequest.submit(
                "concurrency-requester", "Payroll Portal", "READ",
                "Need payroll reports for assigned work."));
        UUID requestId = persisted.getId();
        CyclicBarrier bothTransactionsLoaded = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<String> approval = executor.submit(
                    () -> attemptConcurrentDecision(requestId, bothTransactionsLoaded, true));
            Future<String> rejection = executor.submit(
                    () -> attemptConcurrentDecision(requestId, bothTransactionsLoaded, false));

            String approvalResult = approval.get(20, TimeUnit.SECONDS);
            String rejectionResult = rejection.get(20, TimeUnit.SECONDS);

            long successes = java.util.stream.Stream.of(approvalResult, rejectionResult)
                    .filter("SUCCESS"::equals).count();
            long conflicts = java.util.stream.Stream.of(approvalResult, rejectionResult)
                    .filter("CONFLICT"::equals).count();

            org.junit.jupiter.api.Assertions.assertEquals(1, successes);
            org.junit.jupiter.api.Assertions.assertEquals(1, conflicts);
            AccessRequest finalRequest = repository.findById(requestId).orElseThrow();
            org.junit.jupiter.api.Assertions.assertTrue(
                    finalRequest.getStatus() == com.accessflow.requests.AccessRequestStatus.APPROVED
                            || finalRequest.getStatus() == com.accessflow.requests.AccessRequestStatus.REJECTED);
        } finally {
            executor.shutdownNow();
        }
    }

    private String attemptConcurrentDecision(UUID requestId, CyclicBarrier barrier, boolean approve) {
        try {
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.executeWithoutResult(status -> {
                AccessRequest loaded = repository.findById(requestId).orElseThrow();
                try {
                    barrier.await(10, TimeUnit.SECONDS);
                } catch (Exception exception) {
                    throw new IllegalStateException("Concurrent test synchronization failed", exception);
                }

                if (approve) {
                    loaded.approve("concurrent-approver");
                } else {
                    loaded.reject("concurrent-approver", "Competing concurrent decision.");
                }
                repository.saveAndFlush(loaded);
            });
            return "SUCCESS";
        } catch (OptimisticLockingFailureException exception) {
            return "CONFLICT";
        }
    }

    private String createRequest() throws Exception {
        String requesterToken = loginAndGetToken("requester", "unit-test-requester-value");
        MvcResult result = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + requesterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetResource": "Finance Portal",
                                  "requestedAccessLevel": "READ_ONLY",
                                  "businessJustification": "Need to review monthly finance reports."
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return extractJsonString(result.getResponse().getContentAsString(), "id");
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        return extractJsonString(result.getResponse().getContentAsString(), "accessToken");
    }
    private String extractJsonString(String json, String field) {
        String marker = "\"" + field + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) {
            throw new AssertionError("Missing JSON field: " + field);
        }
        start += marker.length();
        int end = json.indexOf('"', start);
        if (end <= start) {
            throw new AssertionError("Missing JSON string value: " + field);
        }
        return json.substring(start, end);
    }
}

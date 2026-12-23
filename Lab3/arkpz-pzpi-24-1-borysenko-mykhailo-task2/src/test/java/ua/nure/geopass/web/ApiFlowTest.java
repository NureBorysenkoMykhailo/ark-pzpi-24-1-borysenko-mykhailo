package ua.nure.geopass.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * End-to-end test against a real PostgreSQL started by Testcontainers.
 * It also proves that the Flyway schema matches the JPA entities
 * (ddl-auto=validate). It is skipped when Docker is not available.
 */
@SpringBootTest(properties = {
        "geopass.jwt.secret=0123456789abcdef0123456789abcdef",
        "geopass.admin.email=admin@test.local",
        "geopass.admin.password=Test-password-123"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ApiFlowTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:17");

    @Autowired MockMvc mvc;

    @Test
    void curatorWorkflowAndIdempotentMeasurement() throws Exception {
        mvc.perform(get("/api/v1/samples")).andExpect(status().isUnauthorized());
        // A wrong device key is rejected.
        mvc.perform(post("/api/v1/measurements").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Device-Serial", "ST-1").header("X-Device-Key", "wrong")
                        .content("{\"packetId\":\"%s\",\"tagCode\":\"X\",\"massG\":1,\"measuredAt\":\"2026-12-21T10:00:00Z\"}"
                                .formatted(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());

        String token = field(send(post("/api/v1/auth/login"), null,
                "{\"email\":\"admin@test.local\",\"password\":\"Test-password-123\"}"), "accessToken");

        String placeId = field(send(post("/api/v1/origin-places"), token, "{\"name\":\"Quarry\"}"), "id");
        String typeId = field(send(post("/api/v1/sample-types"), token, "{\"name\":\"Clay\"}"), "id");
        String batchId = field(send(post("/api/v1/batches"), token, """
                {"code":"B-1","originPlaceId":"%s","initialMassG":1000,
                 "lossTolerance":0.01,"collectedOn":"2026-12-01"}""".formatted(placeId)), "id");
        String sampleBody = send(post("/api/v1/samples"), token, """
                {"code":"S-1","name":"Kaolin","batchId":"%s","sampleTypeId":"%s"}"""
                .formatted(batchId, typeId));
        String sampleId = field(sampleBody, "id");

        send(post("/api/v1/samples/" + sampleId + "/tag"), token, "{\"tagCode\":\"TAG-1\"}");
        String deviceKey = field(send(post("/api/v1/devices"), token,
                "{\"serial\":\"ST-1\",\"name\":\"Station\"}"), "key");

        String packet = """
                {"packetId":"%s","tagCode":"TAG-1","massG":245.30,
                 "measuredAt":"2026-12-21T10:00:00Z"}""".formatted(UUID.randomUUID());
        var measurement = post("/api/v1/measurements").contentType(MediaType.APPLICATION_JSON)
                .header("X-Device-Serial", "ST-1").header("X-Device-Key", deviceKey).content(packet);
        mvc.perform(measurement).andExpect(status().isCreated());
        // The same packet again: accepted, but not stored twice.
        mvc.perform(measurement).andExpect(status().isOk());

        mvc.perform(get("/api/v1/samples/" + sampleId + "/measurements")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/samples/" + sampleId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.state").value("MEASURED"));

        // Search by text and state.
        mvc.perform(get("/api/v1/samples?q=kaolin&state=MEASURED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        // Move the sample to storage; the journal then holds four entries
        // (REGISTER, MARK, MEASURE, STORE).
        send(post("/api/v1/samples/" + sampleId + "/operations"), token,
                "{\"type\":\"STORE\",\"note\":\"Cabinet 2\"}");
        mvc.perform(get("/api/v1/samples/" + sampleId + "/operations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.length()").value(4));

        // A stale version is a conflict.
        mvc.perform(put("/api/v1/samples/" + sampleId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).header("Accept-Language", "uk")
                        .content("{\"name\":\"New\",\"version\":-1}"))
                .andExpect(status().isConflict());
    }

    @Test
    void requestIdIsReturnedAndMetricsAreProtected() throws Exception {
        mvc.perform(get("/actuator/health").header("X-Request-Id", "test-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "test-123"));
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isUnauthorized());
    }

    @Test
    void analyticsAreReadableByViewersButMoistureMutationRequiresCurator() throws Exception {
        String adminToken = field(send(post("/api/v1/auth/login"), null,
                "{\"email\":\"admin@test.local\",\"password\":\"Test-password-123\"}"), "accessToken");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String placeId = field(send(post("/api/v1/origin-places"), adminToken,
                "{\"name\":\"Quarry-" + suffix + "\"}"), "id");
        String typeId = field(send(post("/api/v1/sample-types"), adminToken,
                "{\"name\":\"Rock-" + suffix + "\"}"), "id");
        String batchId = field(send(post("/api/v1/batches"), adminToken,
                "{\"code\":\"B-" + suffix + "\",\"originPlaceId\":\"" + placeId
                        + "\",\"initialMassG\":100,\"lossTolerance\":0.01,\"collectedOn\":\"2026-12-01\"}"), "id");
        String sampleId = field(send(post("/api/v1/samples"), adminToken,
                "{\"code\":\"S-" + suffix + "\",\"name\":\"Test sample\",\"batchId\":\""
                        + batchId + "\",\"sampleTypeId\":\"" + typeId + "\"}"), "id");
        String viewerEmail = "viewer-" + suffix + "@test.local";
        send(post("/api/v1/auth/register"), null,
                "{\"email\":\"" + viewerEmail + "\",\"password\":\"Viewer-password-123\",\"displayName\":\"Viewer\"}");
        String viewerToken = field(send(post("/api/v1/auth/login"), null,
                "{\"email\":\"" + viewerEmail + "\",\"password\":\"Viewer-password-123\"}"), "accessToken");

        mvc.perform(get("/api/v1/batches/" + batchId + "/balance")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complete").value(false))
                .andExpect(jsonPath("$.unmeasuredSamples").value(1));
        mvc.perform(post("/api/v1/samples/" + sampleId + "/moisture")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"wetMassG\":100,\"dryMassG\":80}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/samples/" + sampleId + "/moisture")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"wetMassG\":100,\"dryMassG\":80}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moisturePct").value(20.0));
    }

    @Test
    void administrativeSettingsAndAuditAreAdminOnly() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "admin-scope-" + suffix + "@test.local";
        send(post("/api/v1/auth/register"), null,
                "{\"email\":\"" + email + "\",\"password\":\"Viewer-password-123\",\"displayName\":\"Viewer\"}");
        String viewerToken = field(send(post("/api/v1/auth/login"), null,
                "{\"email\":\"" + email + "\",\"password\":\"Viewer-password-123\"}"), "accessToken");
        String adminToken = field(send(post("/api/v1/auth/login"), null,
                "{\"email\":\"admin@test.local\",\"password\":\"Test-password-123\"}"), "accessToken");

        mvc.perform(get("/api/v1/admin/settings").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/audit").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/settings").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultLossTolerance").value(0.01));
        mvc.perform(get("/api/v1/admin/audit").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private String send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
            String token, String body) throws Exception {
        request.contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request).andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
    }

    private static String field(String json, String name) {
        return JsonPath.read(json, "$." + name);
    }
}

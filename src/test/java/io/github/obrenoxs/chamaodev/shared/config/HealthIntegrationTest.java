package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HealthIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void health_shouldAnswerUpWithoutDetailsAndWithoutToken() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(content().string(not(containsString("jdbc"))))
                .andExpect(content().string(not(containsString("postgres"))))
                .andExpect(content().string(not(containsString("diskSpace"))));
    }

    @Test
    void probes_shouldBeEnabledAndPublic() throws Exception {
        for (String probe : new String[]{"/actuator/health/liveness", "/actuator/health/readiness"}) {
            mockMvc.perform(get(probe))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components").doesNotExist());
        }
    }

    @Test
    void health_shouldOnlyAcceptGet() throws Exception {
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness"}) {
            assertThat(mockMvc.perform(post(path)).andReturn().getResponse().getStatus()).as("POST " + path)
                    .isGreaterThanOrEqualTo(400);
            assertThat(mockMvc.perform(delete(path)).andReturn().getResponse().getStatus()).as("DELETE " + path)
                    .isGreaterThanOrEqualTo(400);
        }
    }

    @Test
    void everyOtherActuatorEndpointMustStayUnavailable() throws Exception {
        for (String path : new String[]{"/actuator", "/actuator/env", "/actuator/info", "/actuator/metrics",
                "/actuator/beans", "/actuator/mappings", "/actuator/loggers", "/actuator/heapdump",
                "/actuator/threaddump", "/actuator/configprops", "/actuator/conditions", "/actuator/caches",
                "/actuator/flyway", "/actuator/scheduledtasks", "/actuator/shutdown"}) {
            assertThat(mockMvc.perform(get(path)).andReturn().getResponse().getStatus()).as(path)
                    .isGreaterThanOrEqualTo(400);
        }
    }
}

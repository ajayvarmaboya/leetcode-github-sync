
package com.ajay.leetcodegithubauth.health;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "github.client-id=test-client",
    "github.client-secret=test-secret",
    "github.redirect-uri=https://test.chromiumapp.org/",
    "management.endpoint.health.probes.enabled=true"
})
@AutoConfigureMockMvc
class HealthEndpointTest {

    @Autowired
    private MockMvc mockMvc;


    // Test 1: Overall application health

    @Test
    void shouldReturnApplicationHealthUp() throws Exception {

        mockMvc.perform(get("/actuator/health"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.status")
                        .value("UP"));
    }


    // Test 2: Application liveness

    @Test
    void shouldReturnLivenessUp() throws Exception {

        mockMvc.perform(get("/actuator/health/liveness"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.status")
                        .value("UP"));
    }


    // Test 3: Application readiness

    @Test
    void shouldReturnReadinessUp() throws Exception {

        mockMvc.perform(get("/actuator/health/readiness"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.status")
                        .value("UP"));
    }


    // Test 4: Environment endpoint must not be exposed

    @Test
    void shouldNotExposeEnvironmentEndpoint() throws Exception {

        mockMvc.perform(get("/actuator/env"))

                .andExpect(status().isNotFound());
    }


    // Test 5: Configuration properties must not be exposed

    @Test
    void shouldNotExposeConfigurationProperties() throws Exception {

        mockMvc.perform(get("/actuator/configprops"))

                .andExpect(status().isNotFound());
    }


    // Test 6: Internal health details must not be exposed

    @Test
    void shouldNotExposeInternalHealthDetails() throws Exception {

        mockMvc.perform(get("/actuator/health"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.components")
                        .doesNotExist())

                .andExpect(jsonPath("$.details")
                        .doesNotExist());
    }
}

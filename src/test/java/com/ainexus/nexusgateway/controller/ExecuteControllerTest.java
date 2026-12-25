package com.ainexus.nexusgateway.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ainexus.nexusgateway.config.SecurityConfig;
import com.ainexus.nexusgateway.dto.ExecuteResult;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.service.ExecutionService;
import com.ainexus.nexusgateway.service.LoginGuard;
import com.ainexus.nexusgateway.service.LoginHistory;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Starts only the web layer: no database and no AI provider. */
@WebMvcTest(ExecuteController.class)
@Import(SecurityConfig.class)
class ExecuteControllerTest {

    private static final String URL = "/v1/use-cases/insights.narrative/execute";
    private static final String BODY = "{\"inputs\":{\"headcount\":\"120\"}}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ExecutionService service;
    // SecurityConfig needs these two
    @MockitoBean
    private LoginGuard loginGuard;
    @MockitoBean
    private LoginHistory history;

    @Test
    void returnsTheResultAsJson() throws Exception {
        when(service.execute("key", "insights.narrative", Map.of("headcount", "120")))
                .thenReturn(new ExecuteResult("A summary", "FAKE", "fake-model", 1, false,
                        10, 5, new BigDecimal("0.000010"), 100));

        mvc.perform(post(URL).header("X-API-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.output").value("A summary"))
                .andExpect(jsonPath("$.promptVersion").value(1));
    }

    @Test
    void turnsANexusExceptionIntoACleanError() throws Exception {
        when(service.execute(null, "insights.narrative", Map.of("headcount", "120")))
                .thenThrow(new NexusException(401, "INVALID_API_KEY", "API key is missing"));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_API_KEY"))
                .andExpect(jsonPath("$.message").value("API key is missing"));
    }
}

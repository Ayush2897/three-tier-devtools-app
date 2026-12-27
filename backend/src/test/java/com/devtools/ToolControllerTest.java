package com.devtools;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.devtools.controller.ToolController;
import com.devtools.history.HistoryEntry;
import com.devtools.history.HistoryService;
import com.devtools.service.SubnetService;
import com.devtools.service.ToolService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;

@WebMvcTest(ToolController.class)
@Import({ToolService.class, SubnetService.class})
class ToolControllerTest {
    @Autowired MockMvc mvc;
    @MockBean HistoryService history;

    @Test
    void base64EndpointReturnsOutputAndRecordsHistory() throws Exception {
        mvc.perform(post("/api/base64").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"input\":\"hi\",\"mode\":\"encode\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.output").value("aGk="));
        verify(history).record(any(), any(), any());
    }

    @Test
    void invalidInputReturns400WithErrorMessage() throws Exception {
        mvc.perform(post("/api/json").contentType(MediaType.APPLICATION_JSON).content("{\"input\":\"{bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(post("/api/subnet").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void subnetEndpointSerialisesResult() throws Exception {
        mvc.perform(post("/api/subnet").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cidr\":\"10.0.0.0/24\",\"newPrefix\":25}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.privateAddress").value(true))
                .andExpect(jsonPath("$.subnets.length()").value(2));
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void uuidAndTimestampWorkWithoutRequestBody() throws Exception {
        mvc.perform(post("/api/uuid").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.output").isNotEmpty());
        mvc.perform(post("/api/timestamp").contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"0\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iso").value("1970-01-01T00:00:00.000Z"));
    }

    @Test
    void malformedBodyAndUnknownAlgorithmReturn400() throws Exception {
        mvc.perform(post("/api/base64").contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Request body is missing or not valid JSON"));
        mvc.perform(post("/api/hash").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"input\":\"a\",\"algorithm\":\"crc32\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/jwt").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"a.b\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historyListsEntriesAndCanBeCleared() throws Exception {
        when(history.latest()).thenReturn(List.of(new HistoryEntry("json", "{}", "{}")));
        mvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tool").value("json"));
        mvc.perform(delete("/api/history")).andExpect(status().isNoContent());
        verify(history).clear();
    }

    @Test
    void unknownPathsReturn404NotServerError() throws Exception {
        mvc.perform(get("/favicon.ico")).andExpect(status().isNotFound());
        mvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not found"));
    }

    @Test
    void databaseFailureReturns503ForHistory() throws Exception {
        when(history.latest()).thenThrow(new DataAccessResourceFailureException("db down"));
        mvc.perform(get("/api/history"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("History is unavailable (database error)"));
    }
}

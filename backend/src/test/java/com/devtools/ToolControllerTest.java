package com.devtools;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.devtools.controller.ToolController;
import com.devtools.history.HistoryService;
import com.devtools.service.SubnetService;
import com.devtools.service.ToolService;
import org.junit.jupiter.api.Test;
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
}

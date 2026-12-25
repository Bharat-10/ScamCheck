package com.scamcheck.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// blank key, so tests never call Groq
@SpringBootTest(properties = "groq.api.key=")
@AutoConfigureMockMvc
class CheckControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsAResult() throws Exception {
        mvc.perform(post("/api/check").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Share your OTP to get refund\",\"language\":\"en\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value("SCAM"))
                .andExpect(jsonPath("$.explainedBy").value("basic"));
    }

    @Test
    void rejectsAnEmptyMessage() throws Exception {
        mvc.perform(post("/api/check").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}

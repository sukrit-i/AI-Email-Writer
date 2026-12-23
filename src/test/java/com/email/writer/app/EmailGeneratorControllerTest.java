package com.email.writer.app;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EmailGeneratorController.class, HealthController.class})
class EmailGeneratorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmailGeneratorService emailGeneratorService;

    @Test
    void validRequestReturnsStructuredDraft() throws Exception {
        when(emailGeneratorService.generateEmailReply(any())).thenReturn(new EmailDraftResponse(
                "Re: Meeting",
                "Thanks, Friday works.",
                "PROFESSIONAL",
                List.of("Confirm the agenda", "Share dial-in details")));

        mockMvc.perform(post("/api/email/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailContent":"Can we meet Friday?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("Re: Meeting"))
                .andExpect(jsonPath("$.body").value("Thanks, Friday works."))
                .andExpect(jsonPath("$.tone").value("PROFESSIONAL"))
                .andExpect(jsonPath("$.followUpSuggestions[0]").value("Confirm the agenda"));
    }

    @Test
    void blankEmailContentReturnsProblemDetail() throws Exception {
        mockMvc.perform(post("/api/email/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailContent":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }

    @Test
    void invalidToneReturnsProblemDetail() throws Exception {
        mockMvc.perform(post("/api/email/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailContent":"Can we meet Friday?","tone":"ANGRY"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }

    @Test
    void aiGenerationFailureReturnsBadGateway() throws Exception {
        when(emailGeneratorService.generateEmailReply(any()))
                .thenThrow(new AiGenerationException("Received an empty draft from Gemini"));

        mockMvc.perform(post("/api/email/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailContent":"Can we meet Friday?","tone":"FRIENDLY"}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.detail").value("Failed to generate email draft. Please try again."));
    }
}

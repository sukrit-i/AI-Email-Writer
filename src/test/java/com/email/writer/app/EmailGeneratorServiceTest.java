package com.email.writer.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailGeneratorServiceTest {

    @Mock
    private ChatClient.Builder chatClientBuilder;

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec callResponseSpec;

    private EmailGeneratorService emailGeneratorService;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.defaultSystem(any(String.class))).thenReturn(chatClientBuilder);
        when(chatClientBuilder.build()).thenReturn(chatClient);
        emailGeneratorService = new EmailGeneratorService(chatClientBuilder);
    }

    @Test
    void wrapsEmailInDelimitersAndReturnsDraft() {
        EmailDraftResponse draft = new EmailDraftResponse(
                "Re: Invoice",
                "Payment is on the way.",
                "PROFESSIONAL",
                List.of("Send the receipt", "Confirm the amount"));
        stubChatClient(draft);

        EmailDraftResponse result = emailGeneratorService.generateEmailReply(
                new EmailRequest("Please send the invoice.", EmailTone.PROFESSIONAL, "Keep it short"));

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(requestSpec).user(promptCaptor.capture());
        String prompt = promptCaptor.getValue();

        assertTrue(prompt.contains("<email>"));
        assertTrue(prompt.contains("Please send the invoice."));
        assertTrue(prompt.contains("</email>"));
        assertEquals(draft, result);
    }

    @Test
    void nullDraftThrowsAiGenerationException() {
        stubChatClient(null);

        AiGenerationException exception = assertThrows(
                AiGenerationException.class,
                () -> emailGeneratorService.generateEmailReply(
                        new EmailRequest("Hello", null, null)));

        assertEquals("Received an empty draft from Gemini", exception.getMessage());
    }

    @SuppressWarnings("unchecked")
    private void stubChatClient(EmailDraftResponse draft) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.entity(eq(EmailDraftResponse.class), any(Consumer.class))).thenReturn(draft);
    }
}

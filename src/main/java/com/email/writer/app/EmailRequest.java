package com.email.writer.app;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailRequest(
        @NotBlank @Size(max = 8000) String emailContent,
        EmailTone tone,
        @Size(max = 500) String additionalInstructions
) {
    public EmailRequest {
        if (tone == null) {
            tone = EmailTone.PROFESSIONAL;
        }
    }
}

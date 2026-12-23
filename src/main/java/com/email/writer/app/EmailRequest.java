package com.email.writer.app;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailRequest(
        @NotBlank @Size(max = 10000) String emailContent,
        @Size(max = 50) String tone
) {
}

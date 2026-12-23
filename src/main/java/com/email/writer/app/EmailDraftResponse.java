package com.email.writer.app;

import java.util.List;

public record EmailDraftResponse(
        String subject,
        String body,
        String tone,
        List<String> followUpSuggestions
) {
}

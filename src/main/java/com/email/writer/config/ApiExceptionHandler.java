package com.email.writer.config;

import com.email.writer.app.AiGenerationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Bad Request", "Request validation failed");
        problem.setProperty("errors", exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList());
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadable(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Bad Request", "Malformed JSON or invalid field value");
    }

    @ExceptionHandler(AiGenerationException.class)
    public ProblemDetail handleAiGeneration(AiGenerationException exception) {
        if (isRateLimited(exception)) {
            return rateLimitProblem();
        }
        return problem(HttpStatus.BAD_GATEWAY, "Bad Gateway", "Failed to generate email draft. Please try again.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        if (isRateLimited(exception)) {
            return rateLimitProblem();
        }
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", "An unexpected error occurred.");
    }

    private ProblemDetail rateLimitProblem() {
        return problem(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too Many Requests",
                "Gemini API rate limit reached. Wait a moment and retry.");
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }

    private boolean isRateLimited(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message == null) {
                continue;
            }
            String normalized = message.toLowerCase();
            if (normalized.contains("429")
                    || normalized.contains("rate limit")
                    || normalized.contains("too many requests")
                    || normalized.contains("quota")) {
                return true;
            }
        }
        return false;
    }
}

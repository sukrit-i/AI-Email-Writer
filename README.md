# AI-Email-Writer

AI-Email-Writer turns a pasted email into a structured reply draft. A Spring Boot API calls Google Gemini through Spring AI, and a React + Vite page at the repo root collects the email, tone, and optional instructions.

**Tech stack:** Java 21, Spring Boot 4.2.1, Spring AI 2.1.1, Google Gemini `gemini-3.5-flash-lite`, React + Vite, JUnit 5 + Mockito.

## What Changed in v2

- Replaced Spring WebFlux `WebClient.block()` and manual JSON parsing with Spring AI `ChatClient` (`spring-ai-starter-model-google-genai`).
- Upgraded from Spring Boot 3.5.5 + Lombok + legacy `spring-boot-starter-web` to Spring Boot 4.2.1 modular starters (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`) and Java record DTOs.
- Moved from raw `String` replies to schema-validated structured JSON (`EmailDraftResponse`) via `useProviderStructuredOutput().validateSchema()`.
- Wrapped pasted emails in `<email>...</email>` delimiters with a system instruction treating email text as untrusted data to reduce prompt-injection risk.
- Added RFC 9457 `ProblemDetail` error handling (`400`, `429`, `502`, `500`) in `ApiExceptionHandler`, plus offline mocked tests: 7 tests in `EmailGeneratorControllerTest` (`@WebMvcTest` + `@MockitoBean`), `EmailGeneratorServiceTest` (Mockito), and `EmailWriterSbApplicationTests`.
- Fixed the `.gitignore` merge conflict and added `vite.config.js` so `@vitejs/plugin-react` runs cleanly.

## API Endpoints & Contract

### `GET /api/health`

```json
{"status":"ok"}
```

Handled by `HealthController`.

### `POST /api/email/generate`

Handled by `EmailGeneratorController` and `EmailGeneratorService`.

Request body (`EmailRequest`). `tone` is optional and defaults to `PROFESSIONAL` when omitted or `null`. Allowed values: `PROFESSIONAL | CASUAL | FRIENDLY | CONCISE | FORMAL`. `additionalInstructions` is optional (max 500 characters). `emailContent` is required (max 8000 characters).

```json
{
  "emailContent": "Can we move tomorrow's meeting?",
  "tone": "PROFESSIONAL",
  "additionalInstructions": "Politely decline and suggest Friday at 3 PM"
}
```

`200 OK` body (`EmailDraftResponse`):

```json
{
  "subject": "Re: Meeting time",
  "body": "Friday at 3 PM works for me.",
  "tone": "PROFESSIONAL",
  "followUpSuggestions": [
    "Send a calendar invite",
    "Share the agenda"
  ]
}
```

| Status | When | `ProblemDetail` detail |
| --- | --- | --- |
| `400` | Blank or oversized fields (`MethodArgumentNotValidException`) | `Request validation failed`, plus an `errors` list such as `emailContent: must not be blank` |
| `400` | Malformed JSON or an invalid `tone` (`HttpMessageNotReadableException`) | `Malformed JSON or invalid field value` |
| `429` | Gemini rate limit or quota in the exception cause chain | `Gemini API rate limit reached. Wait a moment and retry.` |
| `502` | `AiGenerationException` (empty draft or generation failure) | `Failed to generate email draft. Please try again.` |
| `500` | Any other unexpected exception | `An unexpected error occurred.` |

## Windows PowerShell Quick-Start

### Backend

```powershell
$env:GEMINI_KEY = "YOUR_KEY"
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The API listens on port `8082`.

### Frontend

```powershell
npm install
Copy-Item .env.example .env
npm run build
npm run dev
```

Vite serves the UI on port `5173`. Copying `.env` is optional; without it the app still calls `http://localhost:8082`.

### Environment variables

| Variable | Required | Default |
| --- | --- | --- |
| `GEMINI_KEY` | Yes, to call Gemini | none |
| `GEMINI_MODEL` | No | `gemini-3.5-flash-lite` |
| `SERVER_PORT` | No | `8082` |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173` |
| `VITE_API_BASE_URL` | No | `http://localhost:8082` |

### Sample request

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/email/generate `
  -ContentType "application/json" `
  -Body '{"emailContent":"Can we move tomorrow''s meeting?","tone":"PROFESSIONAL","additionalInstructions":"Politely decline and suggest Friday at 3 PM"}'
```

## Future Improvements

- Persist draft history and versions with PostgreSQL and Flyway.
- Add application-level rate limiting in front of the Gemini call.
- Run the Maven and Vite builds in GitHub Actions CI.

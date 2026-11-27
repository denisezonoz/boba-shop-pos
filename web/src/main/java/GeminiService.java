import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Calls the Gemini API to answer general customer questions (SCRUM-145). This is a
 * plain Q&amp;A proxy: no menu/shop database context (SCRUM-147) and no rate limiting
 * (SCRUM-146) — both are separate, future tickets.
 */
final class GeminiService {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String DEFAULT_MODEL = "gemini-3.8-flash";
    private static final String API_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String SYSTEM_PROMPT =
            "You are a friendly assistant for Boba Wizards Tea House, a boba tea shop. "
            + "Answer customer questions helpfully and concisely, in a warm, upbeat tone. "
            + "You do not have access to the shop's live menu, prices, hours, or order "
            + "history; if asked about specifics like that, say you're not sure and "
            + "suggest asking a team member at the counter.";
    private static final String BLOCKED_REPLY =
            "I can't help with that one. Try asking me something else about boba tea or the shop!";

    private GeminiService() {
    }

    /** Gemini rejected the API key (HTTP 401/403). */
    static final class GeminiAuthException extends IOException {
        GeminiAuthException(String message) {
            super(message);
        }
    }

    /** Gemini is rate-limiting this key (HTTP 429). */
    static final class GeminiRateLimitedException extends IOException {
        GeminiRateLimitedException(String message) {
            super(message);
        }
    }

    /** Sends one message to Gemini and returns reply text (never null/blank). */
    static String generateReply(String apiKey, String message) throws IOException, InterruptedException {
        String model = AppConfig.get("GEMINI_MODEL");
        if (model == null || model.isBlank()) model = DEFAULT_MODEL;

        String requestBody;
        try {
            requestBody = JSON.writeValueAsString(Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", message)))),
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", SYSTEM_PROMPT))),
                    "generationConfig", Map.of("maxOutputTokens", 1024)));
        } catch (IOException exception) {
            throw new IOException("Could not prepare the chatbot request.", exception);
        }

        // Gemini authenticates via an API-key query parameter, not an Authorization
        // header (unlike DeepL) — encode defensively and never log the full URL.
        URI endpoint = URI.create(API_BASE + model + ":generateContent?key="
                + URLEncoder.encode(apiKey, StandardCharsets.UTF_8));
        HttpRequest geminiRequest = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = HTTP.send(geminiRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 401 || response.statusCode() == 403) {
            throw new GeminiAuthException("Gemini rejected the API key (HTTP " + response.statusCode() + ")");
        }
        if (response.statusCode() == 429) {
            throw new GeminiRateLimitedException("Gemini rate limit reached");
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Gemini returned HTTP " + response.statusCode());
        }

        return extractReply(response.body());
    }

    /** Reject incomplete/unexpected shapes instead of silently returning a default. */
    private static String extractReply(String body) throws IOException {
        JsonNode root = JSON.readTree(body);
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            // Safety-blocked prompts are a normal conversational outcome, not a server
            // failure: surface a friendly in-chat message instead of an error.
            String blockReason = root.path("promptFeedback").path("blockReason").asText("");
            if (!blockReason.isBlank()) return BLOCKED_REPLY;
            throw new IOException("Gemini returned no candidates");
        }
        JsonNode firstCandidate = candidates.get(0);
        JsonNode parts = firstCandidate.path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            String finishReason = firstCandidate.path("finishReason").asText("");
            if (finishReason.equals("SAFETY") || finishReason.equals("RECITATION")) return BLOCKED_REPLY;
            throw new IOException("Gemini returned a candidate with no content");
        }
        JsonNode text = parts.get(0).path("text");
        if (!text.isTextual() || text.asText().isBlank()) {
            throw new IOException("Gemini returned an empty reply");
        }
        return text.asText().trim();
    }
}

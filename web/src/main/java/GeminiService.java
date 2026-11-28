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
 * Calls the Gemini API to answer customer questions (SCRUM-145), grounded in the
 * shop's current menu and basic shop info (SCRUM-147) so it doesn't hallucinate
 * drinks, prices, or hours that don't exist. Rate limiting is handled by the caller
 * (SCRUM-146).
 */
final class GeminiService {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String DEFAULT_MODEL = "gemini-3.8-flash";
    private static final String API_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";

    // Shop info the chatbot can answer with (SCRUM-147). Hardcoded like Server's TAX_RATE:
    // this is shop-identity data, not deployment config, so it doesn't belong in .env.
    private static final String SHOP_LOCATION = "301 George Bush Dr, College Station, TX 77840";
    private static final String SHOP_HOURS = "Monday-Saturday 9:00 AM-9:00 PM, Sunday 11:00 AM-7:00 PM";

    private static final String BLOCKED_REPLY =
            "I can't help with that one. Try asking me something else about boba tea or the shop!";

    private GeminiService() {
    }

    /**
     * Builds the system prompt grounding the chatbot in the shop's real menu and basic
     * info, so it answers accurately instead of inventing drinks, prices, or hours.
     *
     * @param menuContext current menu, formatted one drink per line; empty if none on file
     */
    private static String buildSystemPrompt(String menuContext) {
        String menuSection = menuContext.isBlank()
                ? "The menu could not be loaded right now, so you don't know what's on it."
                : "Here is the shop's current menu (name, category, price, and whether it's "
                        + "sold out today):\n" + menuContext;
        return "You are a friendly assistant for Boba Wizards Tea House, a boba tea shop "
                + "located at " + SHOP_LOCATION + ". Hours: " + SHOP_HOURS + ". "
                + "Answer customer questions helpfully and concisely, in a warm, upbeat tone.\n"
                + menuSection + "\n"
                + "Only ever mention drinks, prices, or ingredients that appear in that menu — "
                + "never invent one that isn't listed. If a drink is marked sold out, say so "
                + "rather than recommending it. For anything else not covered by the menu, "
                + "hours, or location above (order status, loyalty points, allergen details "
                + "not in the ingredient list, etc.), say you're not sure and suggest asking "
                + "a team member at the counter.";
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

    /**
     * Sends one message to Gemini and returns reply text (never null/blank).
     *
     * @param menuContext current menu, formatted one drink per line (SCRUM-147); empty if none on file
     */
    static String generateReply(String apiKey, String message, String menuContext)
            throws IOException, InterruptedException {
        String model = AppConfig.get("GEMINI_MODEL");
        if (model == null || model.isBlank()) model = DEFAULT_MODEL;

        String requestBody;
        try {
            requestBody = JSON.writeValueAsString(Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", message)))),
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", buildSystemPrompt(menuContext)))),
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

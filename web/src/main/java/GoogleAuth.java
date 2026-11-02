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

/**
 * Minimal Google OAuth2 (Authorization Code flow) helper: builds the
 * consent-screen URL, exchanges an authorization code for an access token,
 * and fetches the signed-in user's profile.
 *
 * @author Elisa Bibb
 */
final class GoogleAuth {
    private static final String AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";
    private static final String USERINFO_ENDPOINT = "https://www.googleapis.com/oauth2/v3/userinfo";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper JSON = new ObjectMapper();

    /** The signed-in user's email, display name, and avatar URL (name and picture may be null). */
    record UserInfo(String email, String name, String picture) {
    }

    private GoogleAuth() {
    }

    /**
     * Builds the URL that starts Google's consent screen.
     *
     * @param clientId OAuth client id
     * @param redirectUri must exactly match an authorized redirect URI for the client
     * @param state opaque value echoed back on the callback, used to guard against CSRF
     * @return the full authorization URL to redirect the browser to
     */
    static String buildAuthUrl(String clientId, String redirectUri, String state) {
        return AUTH_ENDPOINT
                + "?client_id=" + encode(clientId)
                + "&redirect_uri=" + encode(redirectUri)
                + "&response_type=code"
                + "&scope=" + encode("openid email profile")
                + "&state=" + encode(state);
    }

    /**
     * Exchanges an authorization code for an access token.
     *
     * @param code the code Google sent back to the callback
     * @param clientId OAuth client id
     * @param clientSecret OAuth client secret
     * @param redirectUri must match the one used to obtain the code
     * @return the access token
     * @throws IOException if the request fails or Google returns a non-200 response
     * @throws InterruptedException if the HTTP call is interrupted
     */
    static String exchangeCodeForAccessToken(String code, String clientId, String clientSecret, String redirectUri)
            throws IOException, InterruptedException {
        String form = "code=" + encode(code)
                + "&client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret)
                + "&redirect_uri=" + encode(redirectUri)
                + "&grant_type=authorization_code";

        HttpRequest request = HttpRequest.newBuilder(URI.create(TOKEN_ENDPOINT))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Google token exchange failed: " + response.statusCode() + " " + response.body());
        }
        return JSON.readTree(response.body()).get("access_token").asText();
    }

    /**
     * Fetches the signed-in user's email and name using an access token.
     *
     * @param accessToken token returned by {@link #exchangeCodeForAccessToken}
     * @return the user's profile info
     * @throws IOException if the request fails or Google returns a non-200 response
     * @throws InterruptedException if the HTTP call is interrupted
     */
    static UserInfo fetchUserInfo(String accessToken) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(USERINFO_ENDPOINT))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Google userinfo request failed: " + response.statusCode() + " " + response.body());
        }
        JsonNode node = JSON.readTree(response.body());
        return new UserInfo(
                node.get("email").asText(),
                node.path("name").asText(null),
                node.path("picture").asText(null));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}

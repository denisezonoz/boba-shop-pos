import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Web server for the Boba Wizards Tea House POS. Serves the HTML views from
 * src/main/resources/public and exposes JSON routes under /api that reuse
 * the queries in {@link database}.
 *
 * Required configuration: DB_URL, DB_USER, DB_PASSWORD (from the environment
 * or a local .env file). Optional: PORT (Render sets this automatically;
 * defaults to 7070 locally).
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public final class Server {
    /** Port used when PORT is not set (local development). */
    private static final int DEFAULT_PORT = 7070;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient DEEPL_HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final Set<String> TRANSLATION_LANGUAGES = Set.of(
            "ES", "ZH", "FR", "DE", "JA", "KO", "IT", "PT-BR", "NL");
    private static final int MAX_TRANSLATION_TEXTS = 40;
    private static final int MAX_TRANSLATION_TEXT_LENGTH = 1000;
    private static final int MAX_CHATBOT_MESSAGE_LENGTH = 500;
    private static final int MAX_CHATBOT_REQUESTS_PER_WINDOW = 6;
    private static final long CHATBOT_RATE_LIMIT_WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();
    private static final int MAX_CHATBOT_MESSAGES_PER_SESSION = 10;

    /**
     * Pages that require a signed-in Google session. The Portal Hub and
     * Customer Kiosk stay open to anyone.
     */
    private static final Set<String> PROTECTED_PAGES = Set.of(
            "/cashier.html", "/manager.html", "/kitchen.html");

    /** Credentials shared by every request; each request opens its own connection. */
    private static db_setup credentials;

    /** Google OAuth client id, secret, and redirect URI (SCRUM-58). */
    private static String googleClientId;
    private static String googleClientSecret;
    private static String googleRedirectUri;

    /** Lowercased emails allowed to sign in, from the ALLOWED_EMAILS env var. */
    private static Set<String> allowedEmails;

    private Server() {
    }

    /**
     * One drink in an incoming order. Prices are looked up on the server,
     * never trusted from the browser.
     */
    record OrderLine(int drinkId, int iceLevelId, int sweetnessId, List<Integer> toppingIds) {
    }

    /**
     * Body of POST /api/orders. employeeId is omitted/null for self-serve kiosk orders.
     * source is "cashier" or "kiosk" and defaults to "cashier" when omitted; the
     * Kitchen Display shows it on each ticket. paymentMethod is "card", "cash", or
     * "gift_card"; kiosk orders must include it, cashier orders may omit it (SCRUM-93).
     * tipAmount is the optional tip in dollars; omitted/null means no tip.
     * redeemReward spends loyalty points on a free drink; kiosk orders from a
     * signed-in loyalty customer only (SCRUM-161).
     */
    record OrderRequest(Integer employeeId, String source, String paymentMethod, BigDecimal tipAmount,
                        Boolean redeemReward, List<OrderLine> items) {
    }

    /** Largest tip that fits sales_history.tip_amount NUMERIC(5,2). */
    private static final BigDecimal MAX_TIP = new BigDecimal("999.99");

    /**
     * Sales tax rate applied to kiosk orders (SCRUM-137): Texas state (6.25%) plus the
     * College Station local rate (1.75%). Computed server-side from the drink/topping
     * prices looked up above, never trusted from the browser. Cashier orders are
     * unaffected — out of this ticket's scope, same as tipping.
     */
    private static final BigDecimal TAX_RATE = new BigDecimal("0.0825");

    /** Payment methods a customer can choose at checkout (SCRUM-93). */
    private static final Set<String> PAYMENT_METHODS = Set.of("card", "cash", "gift_card");

    /** Body of POST /api/menu. Ingredient ids include recipe supplies. */
    record MenuItemRequest(String name, String category, BigDecimal price, List<Integer> ingredientIds) {
    }

    /** Body of PATCH /api/menu/{id}; omitting ingredientIds preserves existing links. */
    record MenuItemUpdateRequest(String name, BigDecimal price, List<Integer> ingredientIds) {
    }

    /** Body of PATCH /api/menu/{id}/sold-out. */
    record SoldOutRequest(boolean soldOut) {
    }

    /** Stock is measured in whole servings, matching checkout deductions. */
    record InventoryItemRequest(String name, BigDecimal stock) {
    }

    /** Body of POST /translate. */
    record TranslationRequest(List<String> texts, String targetLanguage) {
    }

    /** Body of POST /chatbot. */
    record ChatbotRequest(String message) {
    }

    /**
     * Starts the web server.
     *
     * @param args unused
     */
    public static void main(String[] args) {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("PostgreSQL JDBC driver is missing from the application.", e);
        }

        requireEnv("DB_URL");
        credentials = new db_setup(requireEnv("DB_USER"), requireEnv("DB_PASSWORD"));
        try (database db = new database(credentials)) {
            db.correctCoffeeCremaName();
        } catch (SQLException exception) {
            // Not fatal: log it and still start, so the web service can bind its port.
            System.err.println("Warning: could not correct the Coffee Crema menu item name: "
                    + exception.getMessage());
        }
        googleClientId = requireEnv("GOOGLE_CLIENT_ID");
        googleClientSecret = requireEnv("GOOGLE_CLIENT_SECRET");
        googleRedirectUri = requireEnv("GOOGLE_REDIRECT_URI");
        allowedEmails = Set.of(requireEnv("ALLOWED_EMAILS").toLowerCase().split("\\s*,\\s*"));
        String configuredPort = AppConfig.get("PORT");
        int port = Integer.parseInt(configuredPort == null
                ? String.valueOf(DEFAULT_PORT) : configuredPort);

        Javalin app = Javalin.create(config ->
                config.staticFiles.add("/public", Location.CLASSPATH));

        app.before(ctx -> {
            if (PROTECTED_PAGES.contains(ctx.path()) && ctx.sessionAttribute("userEmail") == null) {
                ctx.redirect("/login.html");
                ctx.skipRemainingHandlers();
            } else if ((ctx.path().startsWith("/api/manager/") || ctx.path().startsWith("/api/kitchen/"))
                    && ctx.sessionAttribute("userEmail") == null) {
                ctx.status(401).json(Map.of("error", "Not signed in"));
                ctx.skipRemainingHandlers();
            }
        });

        app.get("/api/health", ctx -> ctx.json(Map.of("status", "ok")));
        app.get("/weather", Server::getWeather);
        app.get("/api/menu", ctx -> withDatabase(ctx, db -> ctx.json(db.getMenuItems())));
        app.get("/api/manager/summary", Server::getManagerSummary);
        app.get("/api/manager/reports", Server::getManagerReports);
        app.get("/api/manager/reports/{reportType}", Server::getManagerReport);
        app.get("/api/inventory", ctx -> {
            if (requireSignedIn(ctx)) {
                withDatabase(ctx, db -> ctx.json(db.getInventory()));
            }
        });
        app.post("/api/menu", Server::createMenuItem);
        app.post("/api/inventory", Server::createInventoryItem);
        app.patch("/api/menu/{id}", Server::updateMenuItem);
        app.patch("/api/menu/{id}/sold-out", Server::setMenuItemSoldOut);
        app.get("/api/menu/{id}/recipe", Server::getMenuItemRecipe);
        app.get("/api/options", Server::getOptions);
        app.post("/api/orders", Server::createOrder);
        app.post("/translate", Server::translateKioskText);
        app.post("/chatbot", Server::chatbotReply);
        app.get("/api/kitchen/orders", Server::getKitchenOrders);
        app.post("/api/kitchen/orders/{id}/complete", Server::completeKitchenOrder);
        app.sse("/api/kitchen/stream", KitchenEvents::connect);
        // Public, customer-facing Pending Orders screen (SCRUM-164). Outside /api/kitchen/ so no
        // sign-in is needed; it exposes only ticket numbers, and the stream carries no order data.
        app.get("/api/pending-orders", ctx -> withDatabase(ctx, db -> ctx.json(db.getPendingOrders())));
        app.sse("/api/pending-orders/stream", KitchenEvents::connect);

        app.get("/oauth/login", Server::startGoogleLogin);
        app.get("/oauth/callback", Server::handleGoogleCallback);
        app.get("/oauth/logout", Server::logout);
        app.get("/api/me", Server::getCurrentUser);
        app.get("/api/loyalty", Server::getLoyalty);
        app.post("/api/loyalty/logout", Server::loyaltyLogout);

        app.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(400).json(Map.of("error", e.getMessage())));
        app.exception(SQLException.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("error", "Database error: " + e.getMessage()));
        });
        app.exception(IOException.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(502).json(Map.of("error", "Google sign-in failed: " + e.getMessage()));
        });

        app.start(port);
    }

    /** Public weather endpoint; provider failures must not use the OAuth error handler. */
    static void getWeather(Context ctx) {
        try {
            ctx.json(WeatherService.fetchCurrent());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Weather request interrupted");
            ctx.status(503).json(Map.of("error", "Weather temporarily unavailable"));
        } catch (IOException e) {
            System.err.println("Weather request failed: " + e.getMessage());
            ctx.status(502).json(Map.of("error", "Weather temporarily unavailable"));
        }
    }

    /** Null if this session may send a chatbot message now, else the reason it can't. */
    private static String chatbotRateLimitError(Context ctx) {
        List<Long> timestamps = ctx.sessionAttribute("chatbotRequestTimestamps");
        if (timestamps == null) {
            timestamps = new ArrayList<>();
            ctx.sessionAttribute("chatbotRequestTimestamps", timestamps);
        }
        synchronized (timestamps) {
            Integer sessionTotal = ctx.sessionAttribute("chatbotMessageCount");
            int totalSoFar = sessionTotal == null ? 0 : sessionTotal;
            if (totalSoFar >= MAX_CHATBOT_MESSAGES_PER_SESSION) {
                return "You've reached the chat limit for this visit. Please check back later.";
            }

            long now = System.currentTimeMillis();
            timestamps.removeIf(timestamp -> now - timestamp > CHATBOT_RATE_LIMIT_WINDOW_MILLIS);
            if (timestamps.size() >= MAX_CHATBOT_REQUESTS_PER_WINDOW) {
                return "You've sent several messages quickly. Please wait a bit and try again.";
            }

            timestamps.add(now);
            ctx.sessionAttribute("chatbotMessageCount", totalSoFar + 1);
            return null;
        }
    }

    /** Public chatbot endpoint; Gemini failures must not use the OAuth error handler. */
    private static void chatbotReply(Context ctx) throws SQLException {
        ChatbotRequest request = ctx.bodyAsClass(ChatbotRequest.class);
        if (request == null || request.message() == null || request.message().isBlank()
                || request.message().length() > MAX_CHATBOT_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Provide a non-empty message no longer than "
                    + MAX_CHATBOT_MESSAGE_LENGTH + " characters.");
        }

        String rateLimitError = chatbotRateLimitError(ctx);
        if (rateLimitError != null) {
            ctx.status(429).json(Map.of("error", rateLimitError));
            return;
        }

        String apiKey = AppConfig.get("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            ctx.status(503).json(Map.of("error", "The chatbot is not configured. Set GEMINI_API_KEY on the server."));
            return;
        }

        List<menu_items> menuItems;
        try (database db = new database(credentials)) {
            menuItems = db.getMenuItems();
        }

        try {
            String reply = GeminiService.generateReply(apiKey, request.message().trim(), formatMenuForChatbot(menuItems));
            ctx.json(Map.of("reply", reply));
        } catch (GeminiService.GeminiAuthException exception) {
            ctx.status(503).json(Map.of("error", "Gemini rejected the API key. Check GEMINI_API_KEY on the server."));
        } catch (GeminiService.GeminiRateLimitedException exception) {
            ctx.status(429).json(Map.of(
                    "error", "The chatbot is getting a lot of questions right now. Please try again shortly."));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            ctx.status(502).json(Map.of("error", "The chatbot request was interrupted. Please try again."));
        } catch (IOException exception) {
            System.err.println("Chatbot request failed: " + exception.getMessage());
            ctx.status(502).json(Map.of("error", "The chatbot is temporarily unavailable. Please try again."));
        }
    }

    /**
     * Formats the current menu as plain-text chatbot context (SCRUM-147), one drink per
     * line, so Gemini answers from the real menu instead of inventing drinks or prices.
     */
    private static String formatMenuForChatbot(List<menu_items> menuItems) {
        StringBuilder menuContext = new StringBuilder();
        for (menu_items item : menuItems) {
            menuContext.append("- ").append(item.getName())
                    .append(" (").append(item.getCategory()).append("): $").append(item.getPrice());
            if (item.isSoldOut()) {
                menuContext.append(" [currently sold out]");
            } else if (!item.getDescription().isEmpty()) {
                menuContext.append(" — contains ").append(item.getDescription());
            }
            menuContext.append('\n');
        }
        return menuContext.toString();
    }

    /** Rejects unauthenticated requests to manager endpoints with a JSON error. */
    private static boolean requireSignedIn(Context ctx) {
        if (ctx.sessionAttribute("userEmail") == null) {
            ctx.status(401).json(Map.of("error", "Sign in before managing menu items."));
            return false;
        }
        return true;
    }

    /** Translates the kiosk's visible strings in one request without exposing the API key. */
    private static void translateKioskText(Context ctx) {
        TranslationRequest request = ctx.bodyAsClass(TranslationRequest.class);
        if (request == null || request.texts() == null || request.texts().isEmpty()
                || request.texts().size() > MAX_TRANSLATION_TEXTS
                || request.texts().stream().anyMatch(text -> text == null || text.isBlank()
                        || text.length() > MAX_TRANSLATION_TEXT_LENGTH)) {
            throw new IllegalArgumentException("Provide between 1 and " + MAX_TRANSLATION_TEXTS
                    + " non-empty text values, each no longer than " + MAX_TRANSLATION_TEXT_LENGTH + " characters.");
        }

        String targetLanguage = request.targetLanguage() == null
                ? "" : request.targetLanguage().trim().toUpperCase(Locale.ROOT);
        if (!TRANSLATION_LANGUAGES.contains(targetLanguage)) {
            throw new IllegalArgumentException("Select a supported kiosk language.");
        }

        String authKey = AppConfig.get("DEEPL_AUTH_KEY");
        if (authKey == null || authKey.isBlank()) {
            ctx.status(503).json(Map.of("error", "Translation is not configured. Set DEEPL_AUTH_KEY on the server."));
            return;
        }

        String apiBase = authKey.endsWith(":fx")
                ? "https://api-free.deepl.com" : "https://api.deepl.com";
        String requestBody;
        try {
            requestBody = JSON.writeValueAsString(Map.of(
                    "text", request.texts(),
                    "target_lang", targetLanguage,
                    "context", "Customer-facing bubble tea kiosk text. Translate product names and flavor words "
                            + "into the target language where appropriate."));
        } catch (IOException exception) {
            ctx.status(500).json(Map.of("error", "Could not prepare the translation request."));
            return;
        }
        HttpRequest deeplRequest = HttpRequest.newBuilder()
                .uri(URI.create(apiBase + "/v2/translate"))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "DeepL-Auth-Key " + authKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response;
        try {
            response = DEEPL_HTTP_CLIENT.send(deeplRequest, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            ctx.status(502).json(Map.of("error", "Translation request was interrupted. Please try again."));
            return;
        } catch (IOException exception) {
            ctx.status(502).json(Map.of("error", "Could not reach the translation service. Please try again."));
            return;
        }

        if (response.statusCode() == 456) {
            ctx.status(429).json(Map.of("error", "The DeepL API quota has been reached."));
            return;
        }
        if (response.statusCode() == 401 || response.statusCode() == 403) {
            ctx.status(503).json(Map.of("error", "DeepL rejected the API key. Check DEEPL_AUTH_KEY on the server."));
            return;
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            ctx.status(502).json(Map.of(
                    "error", "The translation service returned an error (HTTP " + response.statusCode() + ")."));
            return;
        }

        JsonNode translations;
        try {
            translations = JSON.readTree(response.body()).path("translations");
        } catch (IOException exception) {
            ctx.status(502).json(Map.of("error", "The translation service returned an invalid response."));
            return;
        }
        if (!translations.isArray() || translations.size() != request.texts().size()) {
            ctx.status(502).json(Map.of("error", "The translation service returned an invalid response."));
            return;
        }
        List<String> translatedTexts = new ArrayList<>();
        for (JsonNode translation : translations) {
            JsonNode translatedText = translation.path("text");
            if (!translatedText.isTextual() || translatedText.asText().isBlank()) {
                ctx.status(502).json(Map.of("error", "The translation service returned an invalid response."));
                return;
            }
            translatedTexts.add(translatedText.asText());
        }
        ctx.json(Map.of("translatedTexts", translatedTexts));
    }

    /** Updates the selected drink's name and price for a signed-in staff member. */
    /** Creates an ingredient available to the existing menu recipe and checkout flow. */
    private static void createInventoryItem(Context ctx) throws SQLException {
        if (!requireSignedIn(ctx)) return;
        InventoryItemRequest request = ctx.bodyAsClass(InventoryItemRequest.class);
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Ingredient name is required.");
        }
        BigDecimal stock = request.stock();
        if (stock == null || stock.signum() < 0
                || stock.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0
                || stock.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Starting stock must be a whole number between 0 and 2147483647 servings.");
        }
        withDatabase(ctx, db -> {
            try {
                ctx.status(201).json(db.insertInventoryItem(request.name().trim(), stock.intValueExact()));
            } catch (SQLException exception) {
                if ("23505".equals(exception.getSQLState())) {
                    ctx.status(409).json(Map.of("error", "An ingredient with this name already exists."));
                } else {
                    throw exception;
                }
            }
        });
    }

    /** Retrieves a recipe only for signed-in staff. */
    private static void getMenuItemRecipe(Context ctx) throws SQLException {
        if (!requireSignedIn(ctx)) return;
        int id = Integer.parseInt(ctx.pathParam("id"));
        if (id <= 0) throw new IllegalArgumentException("A valid menu item id is required.");
        withDatabase(ctx, db -> {
            List<Integer> recipe = db.getDrinkRecipe(id);
            if (recipe == null) {
                ctx.status(404).json(Map.of("error", "This menu item no longer exists. Refresh the menu."));
            } else {
                ctx.json(recipe);
            }
        });
    }

    /** Validates a replacement recipe, preserving the recipe when omitted. */
    static List<Integer> validateRecipe(List<Integer> recipe) {
        if (recipe == null) return null;
        if (recipe.isEmpty()) throw new IllegalArgumentException("Select at least one ingredient.");
        Set<Integer> ids = new java.util.HashSet<>();
        for (Integer id : recipe) {
            if (id == null || id <= 0 || !ids.add(id)) {
                throw new IllegalArgumentException("Ingredient ids must be valid and unique.");
            }
        }
        return List.copyOf(recipe);
    }

    /** Updates item details and, when supplied, its recipe in one transaction. */
    private static void updateMenuItem(Context ctx) throws SQLException {
        if (!requireSignedIn(ctx)) {
            return;
        }
        int id;
        try {
            id = Integer.parseInt(ctx.pathParam("id"));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("A valid menu item id is required.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("A valid menu item id is required.");
        }
        MenuItemUpdateRequest request = ctx.bodyAsClass(MenuItemUpdateRequest.class);
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Name is required.");
        }
        BigDecimal price = request.price();
        if (price == null || price.signum() < 0 || price.compareTo(new BigDecimal("999.99")) > 0
                || price.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Price must be between 0.00 and 999.99 with at most two decimal places.");
        }
        List<Integer> recipe = validateRecipe(request.ingredientIds());
        final int drinkId = id;
        withDatabase(ctx, db -> {
            try {
                boolean updated = recipe == null
                        ? db.updateDrinkDetails(drinkId, request.name().trim(), price)
                        : db.updateDrinkWithRecipe(drinkId, request.name().trim(), price, recipe);
                if (!updated) {
                    ctx.status(404).json(Map.of("error", "This menu item no longer exists. Refresh the menu."));
                    return;
                }
                ctx.json(Map.of("id", drinkId, "name", request.name().trim(), "price", price));
            } catch (SQLException exception) {
                if ("23505".equals(exception.getSQLState())) {
                    ctx.status(409).json(Map.of("error", "A menu item with this name already exists."));
                } else if ("23503".equals(exception.getSQLState())) {
                    ctx.status(400).json(Map.of("error", "A selected ingredient no longer exists. Reopen the editor and try again."));
                } else {
                    throw exception;
                }
            }
        });
    }

    /** PATCH /api/menu/{id}/sold-out: marks a drink sold out or available again. */
    private static void setMenuItemSoldOut(Context ctx) throws SQLException {
        if (!requireSignedIn(ctx)) {
            return;
        }
        int id;
        try {
            id = Integer.parseInt(ctx.pathParam("id"));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("A valid menu item id is required.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("A valid menu item id is required.");
        }
        SoldOutRequest request = ctx.bodyAsClass(SoldOutRequest.class);
        withDatabase(ctx, db -> {
            if (!db.setDrinkSoldOut(id, request.soldOut())) {
                ctx.status(404).json(Map.of("error", "This menu item no longer exists. Refresh the menu."));
                return;
            }
            ctx.json(Map.of("id", id, "soldOut", request.soldOut()));
        });
    }

    /** Validates and saves a drink and its ingredient links in one transaction. */
    private static void createMenuItem(Context ctx) throws SQLException {
        if (!requireSignedIn(ctx)) {
            return;
        }
        MenuItemRequest request = ctx.bodyAsClass(MenuItemRequest.class);
        if (request == null || request.name() == null || request.name().isBlank()
                || request.category() == null || request.category().isBlank()) {
            throw new IllegalArgumentException("Name and category are required.");
        }
        BigDecimal price = request.price();
        if (price == null || price.signum() < 0 || price.compareTo(new BigDecimal("999.99")) > 0
                || price.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Price must be between 0.00 and 999.99 with at most two decimal places.");
        }
        List<Integer> ids = request.ingredientIds();
        if (ids == null || ids.isEmpty()
                || ids.stream().anyMatch(id -> id == null || id <= 0)
                || new java.util.HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Select at least one ingredient; ingredient ids must be valid and unique.");
        }
        String name = request.name().trim();
        String category = request.category().trim();
        withDatabase(ctx, db -> {
            Set<Integer> inventoryIds = new java.util.HashSet<>();
            for (inventory_item item : db.getInventory()) {
                inventoryIds.add(item.getId());
            }
            if (!inventoryIds.containsAll(ids)) {
                throw new IllegalArgumentException("A selected ingredient no longer exists. Refresh the page and try again.");
            }
            try {
                int id = db.insertDrinkWithIngredients(name, category, price, ids);
                ctx.status(201).json(new menu_items(id, name, category, price, false));
            } catch (SQLException exception) {
                if ("23505".equals(exception.getSQLState())) {
                    ctx.status(409).json(Map.of("error", "A menu item with this name already exists."));
                } else if ("23503".equals(exception.getSQLState())) {
                    ctx.status(400).json(Map.of("error", "A selected ingredient no longer exists. Refresh the page and try again."));
                } else {
                    throw exception;
                }
            }
        });
    }

    /**
     * GET /api/manager/summary: returns lifetime sales KPIs and the rolling past-hour total.
     */
    private static void getManagerSummary(Context ctx) throws SQLException {
        withDatabase(ctx, db -> {
            database.SalesHistorySummary summary = db.getSalesHistorySummary();
            database.SalesSummary recent = db.getSalesWithinPastHour();
            BigDecimal averageOrder = summary.getTotalOrders() == 0
                    ? BigDecimal.ZERO
                    : summary.getTotalSales().divide(
                            BigDecimal.valueOf(summary.getTotalOrders()), 2, RoundingMode.HALF_UP);
            ctx.json(Map.of(
                    "totalSales", summary.getTotalSales(),
                    "totalOrders", summary.getTotalOrders(),
                    "averageOrder", averageOrder,
                    "pastHourSales", recent.getSalesTotal(),
                    "pastHourOrders", recent.getOrderCount()));
        });
    }

    /**
     * GET /api/manager/reports: lists report types and the latest available sales date.
     */
    private static void getManagerReports(Context ctx) throws SQLException {
        withDatabase(ctx, db -> {
            LocalDate latestSaleDate = db.getSalesHistorySummary().getLastDate();
            Map<String, Object> response = new HashMap<>();
            response.put("reports", List.of(
                    Map.of(
                            "id", "x-report",
                            "name", "X Report",
                            "description", "Hourly order counts, sales, and tips for a selected day.",
                            "dateMode", "single"),
                    Map.of(
                            "id", "sales-by-drink",
                            "name", "Sales by drink",
                            "description", "Drink sales and order counts over a selected date range.",
                            "dateMode", "range"),
                    Map.of(
                            "id", "inventory-usage",
                            "name", "Product usage",
                            "description", "Estimated inventory ingredients used over a selected date range.",
                            "dateMode", "range")));
            response.put("latestSaleDate", latestSaleDate == null ? null : latestSaleDate.toString());
            ctx.json(response);
        });
    }

    /**
     * GET /api/manager/reports/{reportType}: runs a read-only report for the requested period.
     */
    private static void getManagerReport(Context ctx) throws SQLException {
        String reportType = ctx.pathParam("reportType");
        switch (reportType) {
            case "x-report" -> {
                LocalDate date = parseReportDate(ctx.queryParam("date"), "date");
                withDatabase(ctx, db -> ctx.json(Map.of(
                        "type", reportType,
                        "date", date.toString(),
                        "data", db.getHourlySales(date))));
            }
            case "hourly-sales" -> {
                LocalDate date = parseReportDate(ctx.queryParam("date"), "date");
                withDatabase(ctx, db -> ctx.json(Map.of(
                        "type", reportType,
                        "date", date.toString(),
                        "data", db.getHourlySales(date))));
            }
            case "sales-by-drink" -> {
                LocalDate start = parseReportDate(ctx.queryParam("startDate"), "startDate");
                LocalDate end = parseReportDate(ctx.queryParam("endDate"), "endDate");
                validateReportRange(start, end);
                withDatabase(ctx, db -> ctx.json(Map.of(
                        "type", reportType,
                        "startDate", start.toString(),
                        "endDate", end.toString(),
                        "data", db.getSalesByItem(start, end))));
            }
            case "inventory-usage" -> {
                LocalDate start = parseReportDate(ctx.queryParam("startDate"), "startDate");
                LocalDate end = parseReportDate(ctx.queryParam("endDate"), "endDate");
                validateReportRange(start, end);
                withDatabase(ctx, db -> ctx.json(Map.of(
                        "type", reportType,
                        "startDate", start.toString(),
                        "endDate", end.toString(),
                        "data", db.getInventoryUsage(start, end))));
            }
            default -> throw new IllegalArgumentException("Unknown report type: " + reportType);
        }
    }

    private static LocalDate parseReportDate(String value, String parameterName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A " + parameterName + " is required.");
        }
        try {
            return LocalDate.parse(value);
        } catch (java.time.format.DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    parameterName + " must be a valid date in YYYY-MM-DD format.", exception);
        }
    }

    private static void validateReportRange(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("The end date cannot be before the start date.");
        }
    }

    /**
     * GET /api/options: sweetness, ice, toppings, and cashiers for the order screens.
     */
    private static void getOptions(Context ctx) throws SQLException {
        withDatabase(ctx, db -> {
            List<Map<String, Object>> employees = new ArrayList<>();
            for (database.EmployeeOption option : db.getEmployeeOptions()) {
                employees.add(Map.of("id", option.getId(), "name", option.toString()));
            }
            ctx.json(Map.of(
                    "sweetness", db.getSweetnessOptions(),
                    "iceLevels", db.getIceLevels(),
                    "toppings", db.getToppings(),
                    "employees", employees));
        });
    }

    /**
     * POST /api/orders: saves an order and returns its order id.
     */
    private static void createOrder(Context ctx) throws SQLException {
        OrderRequest request = ctx.bodyAsClass(OrderRequest.class);
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("An order needs at least one drink.");
        }
        String source = request.source() == null ? "cashier" : request.source();
        if (!source.equals("cashier") && !source.equals("kiosk")) {
            throw new IllegalArgumentException("Order source must be 'cashier' or 'kiosk'.");
        }
        // Loyalty is a kiosk feature: the customer signs in with Google on the kiosk (SCRUM-159).
        String loyaltyEmail = source.equals("kiosk") ? ctx.sessionAttribute("customerEmail") : null;
        boolean redeemReward = Boolean.TRUE.equals(request.redeemReward());
        if (redeemReward && loyaltyEmail == null) {
            throw new IllegalArgumentException("Sign in to your rewards account to redeem a free drink.");
        }
        String paymentMethod = request.paymentMethod();
        if (paymentMethod == null && source.equals("kiosk")) {
            throw new IllegalArgumentException("Choose a payment method.");
        }
        if (paymentMethod != null && !PAYMENT_METHODS.contains(paymentMethod)) {
            throw new IllegalArgumentException("Payment method must be 'card', 'cash', or 'gift_card'.");
        }
        BigDecimal tipAmount = request.tipAmount() == null ? BigDecimal.ZERO : request.tipAmount();
        if (tipAmount.signum() < 0 || tipAmount.compareTo(MAX_TIP) > 0) {
            throw new IllegalArgumentException("Tip must be between $0.00 and $999.99.");
        }
        if (tipAmount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Tip can't have fractions of a cent.");
        }

        withDatabase(ctx, db -> {
            Map<Integer, BigDecimal> drinkPrices = new HashMap<>();
            for (menu_items item : db.getMenuItems()) {
                drinkPrices.put(item.getId(), item.getPrice());
            }
            Map<Integer, BigDecimal> toppingPrices = new HashMap<>();
            for (database.ToppingOption topping : db.getToppings()) {
                toppingPrices.put(topping.getId(), topping.getPrice());
            }

            List<database.SaleItem> sales = new ArrayList<>();
            for (OrderLine line : request.items()) {
                BigDecimal drinkPrice = drinkPrices.get(line.drinkId());
                if (drinkPrice == null) {
                    throw new IllegalArgumentException("Unknown drink id " + line.drinkId());
                }
                List<Integer> toppingIds = line.toppingIds() == null ? List.of() : line.toppingIds();
                List<BigDecimal> prices = new ArrayList<>();
                for (Integer id : toppingIds) {
                    BigDecimal price = toppingPrices.get(id);
                    if (price == null) {
                        throw new IllegalArgumentException("Unknown topping id " + id);
                    }
                    prices.add(price);
                }
                sales.add(new database.SaleItem(
                        line.drinkId(), line.iceLevelId(), line.sweetnessId(),
                        toppingIds, drinkPrice, prices));
            }

            // Free drink reward (SCRUM-161): the most expensive drink's base price becomes
            // zero; its toppings are still charged. Saving the sale at $0 keeps sales
            // reports accurate. insertOrder deducts the points in the same transaction.
            BigDecimal rewardAmount = BigDecimal.ZERO;
            if (redeemReward) {
                int freeIndex = 0;
                for (int i = 1; i < sales.size(); i++) {
                    if (sales.get(i).getDrinkPrice().compareTo(sales.get(freeIndex).getDrinkPrice()) > 0) {
                        freeIndex = i;
                    }
                }
                database.SaleItem free = sales.get(freeIndex);
                rewardAmount = free.getDrinkPrice();
                sales.set(freeIndex, new database.SaleItem(
                        free.getDrinkId(), free.getIceLevelId(), free.getSweetnessId(),
                        free.getToppingIds(), BigDecimal.ZERO, free.getToppingPrices()));
            }

            // Tax applies to kiosk self-checkout only (cashier is out of this ticket's scope,
            // same as tipping); subtotal is the server-computed drink + topping total.
            BigDecimal taxAmount = BigDecimal.ZERO;
            if (source.equals("kiosk")) {
                BigDecimal subtotal = BigDecimal.ZERO;
                for (database.SaleItem sale : sales) {
                    subtotal = subtotal.add(sale.getDrinkPrice()).add(sale.getToppingTotal());
                }
                taxAmount = subtotal.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
            }

            database.CreatedOrder created = db.insertOrder(
                    request.employeeId(), source, paymentMethod, tipAmount, taxAmount, sales,
                    loyaltyEmail, redeemReward);
            Map<String, Object> response = new HashMap<>();
            response.put("orderId", created.orderId());
            response.put("orderNumber", created.dailyNumber());
            response.put("taxAmount", taxAmount);
            response.put("rewardAmount", rewardAmount);
            database.LoyaltyResult loyalty = created.loyalty();
            if (loyalty != null) {
                response.put("loyalty", Map.of(
                        "pointsEarned", loyalty.pointsEarned(),
                        "pointsRedeemed", loyalty.pointsRedeemed(),
                        "pointsBalance", loyalty.pointsBalance(),
                        "tier", Loyalty.tierFor(loyalty.lifetimePoints()).name()));
            }
            ctx.status(201).json(response);
            // The order is committed; open Kitchen Displays reload and show it (SCRUM-25).
            KitchenEvents.orderCreated(created.orderId(), source);
        });
    }

    /**
     * GET /api/kitchen/orders?view=active|completed: Kitchen Display tickets (SCRUM-24).
     * Active (the default) is every open order, oldest first; completed is today's
     * completed orders, newest first. Requires a signed-in session (see app.before).
     */
    private static void getKitchenOrders(Context ctx) throws SQLException {
        String view = ctx.queryParam("view");
        if (view != null && !view.equals("active") && !view.equals("completed")) {
            throw new IllegalArgumentException("view must be 'active' or 'completed'.");
        }
        boolean completed = "completed".equals(view);
        withDatabase(ctx, db -> ctx.json(db.getKitchenOrders(completed)));
    }

    /**
     * POST /api/kitchen/orders/{id}/complete: marks an order complete (SCRUM-26).
     * Completing an already-completed order also succeeds, so double taps and
     * multiple kitchen screens are harmless. Requires a signed-in session (see app.before).
     */
    private static void completeKitchenOrder(Context ctx) throws SQLException {
        int orderId;
        try {
            orderId = Integer.parseInt(ctx.pathParam("id"));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("A valid order id is required.");
        }
        if (orderId <= 0) {
            throw new IllegalArgumentException("A valid order id is required.");
        }
        withDatabase(ctx, db -> {
            if (!db.completeKitchenOrder(orderId)) {
                ctx.status(404).json(Map.of("error", "Order #" + orderId + " was not found."));
                return;
            }
            ctx.json(Map.of("orderId", orderId, "completed", true));
            // Other open Kitchen Displays move the ticket to Completed too (SCRUM-25).
            KitchenEvents.orderCompleted(orderId);
        });
    }

    /**
     * GET /oauth/login: redirects to Google's consent screen.
     * With ?for=kiosk, a customer signs in to their loyalty account instead of
     * staff signing in (SCRUM-159); see handleGoogleCallback.
     */
    private static void startGoogleLogin(Context ctx) {
        String state = UUID.randomUUID().toString();
        ctx.sessionAttribute("oauthState", state);
        ctx.sessionAttribute("oauthPurpose", "kiosk".equals(ctx.queryParam("for")) ? "kiosk" : "staff");
        ctx.redirect(GoogleAuth.buildAuthUrl(googleClientId, googleRedirectUri, state));
    }

    /**
     * GET /oauth/callback: exchanges the authorization code for an access token,
     * fetches the signed-in user's profile, and stores it in the session.
     */
    private static void handleGoogleCallback(Context ctx) throws IOException, InterruptedException {
        String googleError = ctx.queryParam("error");
        if (googleError != null) {
            ctx.status(401).result("Google sign-in failed: " + googleError);
            return;
        }

        String state = ctx.queryParam("state");
        String expectedState = ctx.sessionAttribute("oauthState");
        if (state == null || !state.equals(expectedState)) {
            ctx.status(400).result("Invalid or expired OAuth state.");
            return;
        }
        ctx.sessionAttribute("oauthState", null);
        boolean customerSignIn = "kiosk".equals(ctx.sessionAttribute("oauthPurpose"));
        ctx.sessionAttribute("oauthPurpose", null);

        String code = ctx.queryParam("code");
        if (code == null) {
            ctx.status(400).result("Missing authorization code.");
            return;
        }

        String accessToken = GoogleAuth.exchangeCodeForAccessToken(
                code, googleClientId, googleClientSecret, googleRedirectUri);
        GoogleAuth.UserInfo userInfo = GoogleAuth.fetchUserInfo(accessToken);

        if (customerSignIn) {
            // Any Google account can join the loyalty program. This never sets
            // userEmail, so a customer sign-in grants no staff access.
            try (database db = new database(credentials)) {
                db.upsertLoyaltyAccount(userInfo.email(), userInfo.name());
            } catch (SQLException exception) {
                exception.printStackTrace();
                ctx.status(500).result("Could not load your rewards account. Please try again.");
                return;
            }
            ctx.req().changeSessionId();
            ctx.sessionAttribute("customerEmail", userInfo.email().toLowerCase(Locale.ROOT));
            ctx.redirect("/kiosk.html#rewards");
            return;
        }

        if (!allowedEmails.contains(userInfo.email().toLowerCase())) {
            ctx.status(403).result("This Google account isn't authorized for this app.");
            return;
        }

        // Rotate the session id on privilege escalation so a pre-login id can't be reused (session fixation).
        ctx.req().changeSessionId();
        ctx.sessionAttribute("userEmail", userInfo.email());
        ctx.sessionAttribute("userName", userInfo.name());
        ctx.sessionAttribute("userPicture", userInfo.picture());
        ctx.redirect("/login.html");
    }

    /**
     * GET /oauth/logout: clears the signed-in user's session.
     */
    private static void logout(Context ctx) {
        ctx.req().getSession().invalidate();
        ctx.redirect("/login.html");
    }

    /**
     * GET /api/me: the signed-in user's email, name, and picture, or 401 if not signed in.
     */
    private static void getCurrentUser(Context ctx) {
        String email = ctx.sessionAttribute("userEmail");
        if (email == null) {
            ctx.status(401).json(Map.of("error", "Not signed in"));
            return;
        }
        String name = ctx.sessionAttribute("userName");
        String picture = ctx.sessionAttribute("userPicture");
        Map<String, String> user = new HashMap<>();
        user.put("email", email);
        user.put("name", name == null ? "" : name);
        user.put("picture", picture);
        ctx.json(user);
    }

    /**
     * GET /api/loyalty: the signed-in kiosk customer's points, tier, and reward
     * status, or {"signedIn": false} (SCRUM-159, SCRUM-160).
     */
    private static void getLoyalty(Context ctx) throws SQLException {
        String email = ctx.sessionAttribute("customerEmail");
        if (email == null) {
            ctx.json(Map.of("signedIn", false, "rewardCost", Loyalty.REWARD_COST));
            return;
        }
        withDatabase(ctx, db -> {
            database.LoyaltyAccount account = db.getLoyaltyAccount(email);
            if (account == null) {
                ctx.sessionAttribute("customerEmail", null);
                ctx.json(Map.of("signedIn", false, "rewardCost", Loyalty.REWARD_COST));
                return;
            }
            ctx.json(Loyalty.summary(account.email(), account.name(), account.points(),
                    account.lifetimePoints(), account.visits()));
        });
    }

    /**
     * POST /api/loyalty/logout: signs the kiosk customer out of their loyalty
     * account without touching any staff session on the same browser.
     */
    private static void loyaltyLogout(Context ctx) {
        ctx.sessionAttribute("customerEmail", null);
        ctx.json(Map.of("signedIn", false));
    }

    /** Work that needs an open database connection. */
    @FunctionalInterface
    private interface DatabaseWork {
        void run(database db) throws SQLException;
    }

    /**
     * Opens a connection for one request and always closes it afterwards.
     * A connection per request keeps concurrent orders from sharing a transaction.
     */
    private static void withDatabase(Context ctx, DatabaseWork work) throws SQLException {
        try (database db = new database(credentials)) {
            work.run(db);
        }
    }

    /**
     * Returns a configuration value or stops the server with a clear message.
     */
    private static String requireEnv(String name) {
        String value = AppConfig.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing configuration value " + name + " (set it in .env or the process environment)");
        }
        return value;
    }
}
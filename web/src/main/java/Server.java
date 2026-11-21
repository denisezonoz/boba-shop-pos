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
     */
    record OrderRequest(Integer employeeId, String source, String paymentMethod, BigDecimal tipAmount,
                        List<OrderLine> items) {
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
            throw new IllegalStateException("Could not correct the Coffee Crema menu item name.", exception);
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
                    request.employeeId(), source, paymentMethod, tipAmount, taxAmount, sales);
            ctx.status(201).json(Map.of(
                    "orderId", created.orderId(), "orderNumber", created.dailyNumber(), "taxAmount", taxAmount));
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
     */
    private static void startGoogleLogin(Context ctx) {
        String state = UUID.randomUUID().toString();
        ctx.sessionAttribute("oauthState", state);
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

        String code = ctx.queryParam("code");
        if (code == null) {
            ctx.status(400).result("Missing authorization code.");
            return;
        }

        String accessToken = GoogleAuth.exchangeCodeForAccessToken(
                code, googleClientId, googleClientSecret, googleRedirectUri);
        GoogleAuth.UserInfo userInfo = GoogleAuth.fetchUserInfo(accessToken);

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
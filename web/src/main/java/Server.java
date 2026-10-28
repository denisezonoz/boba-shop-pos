import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Web server for the Boba Shop POS. Serves the HTML views from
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

    /** Credentials shared by every request; each request opens its own connection. */
    private static db_setup credentials;

    private Server() {
    }

    /**
     * One drink in an incoming order. Prices are looked up on the server,
     * never trusted from the browser.
     */
    record OrderLine(int drinkId, int iceLevelId, int sweetnessId, List<Integer> toppingIds) {
    }

    /** Body of POST /api/orders. */
    record OrderRequest(int employeeId, List<OrderLine> items) {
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
        String configuredPort = AppConfig.get("PORT");
        int port = Integer.parseInt(configuredPort == null
                ? String.valueOf(DEFAULT_PORT) : configuredPort);

        Javalin app = Javalin.create(config ->
                config.staticFiles.add("/public", Location.CLASSPATH));

        app.get("/api/health", ctx -> ctx.json(Map.of("status", "ok")));
        app.get("/api/menu", ctx -> withDatabase(ctx, db -> ctx.json(db.getMenuItems())));
        app.get("/api/options", Server::getOptions);
        app.post("/api/orders", Server::createOrder);

        app.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(400).json(Map.of("error", e.getMessage())));
        app.exception(SQLException.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("error", "Database error: " + e.getMessage()));
        });

        app.start(port);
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

            int orderId = db.insertOrder(request.employeeId(), sales);
            ctx.status(201).json(Map.of("orderId", orderId));
        });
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

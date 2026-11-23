import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.math.BigDecimal;

/**
 * Opens the PostgreSQL connection, manages records, and retrieves sales reports.
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public final class database implements AutoCloseable {
    /**
     * PostgreSQL connection URL, read from the DB_URL configuration.
     */
    private static final String DB_URL = AppConfig.get("DB_URL");

    /**
     * Connection.
     */
    private final Connection connection;

    /**
     * Opens a database connection using the supplied credentials.
     *
     * @param credentials database connection credentials
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if credentials are null
     */
    public database(db_setup credentials) throws SQLException {
        if (credentials == null) {
            throw new IllegalArgumentException("Database credentials are required.");
        }

        Properties props = new Properties();
        props.setProperty("user", credentials.getUser());
        props.setProperty("password", credentials.getPswd());
        // Fail fast instead of hanging forever if the database is unreachable.
        props.setProperty("connectTimeout", "10");
        props.setProperty("loginTimeout", "10");
        connection = DriverManager.getConnection(DB_URL, props);
    }

    /**
     * Retrieves drinks ordered by drink id.
     *
     * @return menu items
     * @throws SQLException if the database operation fails
     */
    /**
     * Recipe items that aren't flavor-relevant and shouldn't show up in a drink's
     * description on the Customer Kiosk (SCRUM-181): packaging and consumable supplies.
     */
    private static final String[] RECIPE_SUPPLY_ITEMS =
            {"Ice", "Cup", "Sealing Film", "Boba Straw", "Napkin"};

    public List<menu_items> getMenuItems() throws SQLException {
        List<menu_items> menuItems = new ArrayList<>();

        // description is a scalar subquery (one row per drink, no join fan-out) listing the
        // drink's recipe ingredients (tea/coffee/matcha base, milk, etc.), excluding packaging.
        String placeholders = String.join(", ", java.util.Collections.nCopies(RECIPE_SUPPLY_ITEMS.length, "?"));
        String query = "SELECT d.drink_id, d.name, d.category, d.price, d.sold_out, "
                + "ARRAY(SELECT i.name FROM drink_ingredient di JOIN inventory i ON i.item_id = di.item_id "
                + "WHERE di.drink_id = d.drink_id ORDER BY i.item_id) AS ingredients, "
                + "(SELECT string_agg(i.name, ', ' ORDER BY i.name) "
                + "FROM drink_ingredient di JOIN inventory i ON i.item_id = di.item_id "
                + "WHERE di.drink_id = d.drink_id AND i.name NOT IN (" + placeholders + ")) AS description "
                + "FROM drink d ORDER BY d.drink_id";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            int index = 1;
            for (String item : RECIPE_SUPPLY_ITEMS) {
                statement.setString(index++, item);
            }
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    menuItems.add(new menu_items(
                            results.getInt("drink_id"),
                            results.getString("name"),
                            results.getString("category"),
                            results.getBigDecimal("price"),
                            results.getBoolean("sold_out"),
                            List.of((String[]) results.getArray("ingredients").getArray()),
                            results.getString("description")));
                }
            }
        }

        return menuItems;
    }

    /**
     * Corrects the existing menu spelling without changing the drink's ID or recipe links.
     *
     * @throws SQLException if the database update fails
     */
    public void correctCoffeeCremaName() throws SQLException {
        String query = "UPDATE drink SET name = ? WHERE name = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            // Runs at startup; don't block the server from starting if the row is locked.
            statement.setQueryTimeout(10);
            statement.setString(1, "Coffee Crema");
            statement.setString(2, "Coffee Creama");
            statement.executeUpdate();
        }
    }

    /**
     * Retrieves sweetness options ordered by percentage.
     *
     * @return sweetness options
     * @throws SQLException if the database operation fails
     */
    public List<SweetnessOption> getSweetnessOptions() throws SQLException {
        List<SweetnessOption> options = new ArrayList<>();
        String query = "SELECT sweetness_id, percent FROM sweetness ORDER BY percent";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                options.add(new SweetnessOption(
                        results.getInt("sweetness_id"),
                        results.getInt("percent")));
            }
        }

        return options;
    }

    /**
     * Retrieves ice levels ordered by id.
     *
     * @return ice levels
     * @throws SQLException if the database operation fails
     */
    public List<IceLevelOption> getIceLevels() throws SQLException {
        List<IceLevelOption> options = new ArrayList<>();
        String query = "SELECT ice_level_id, name FROM ice_level ORDER BY ice_level_id";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                options.add(new IceLevelOption(
                        results.getInt("ice_level_id"),
                        results.getString("name")));
            }
        }

        return options;
    }

    /**
     * Retrieves topping options ordered by topping id.
     *
     * @return toppings
     * @throws SQLException if the database operation fails
     */
    public List<ToppingOption> getToppings() throws SQLException {
        List<ToppingOption> options = new ArrayList<>();
        String query = "SELECT topping_id, name, price FROM topping ORDER BY topping_id";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                options.add(new ToppingOption(
                        results.getInt("topping_id"),
                        results.getString("name"),
                        results.getBigDecimal("price")));
            }
        }

        return options;
    }

    // Employee Start
    /**
     * Retrieves employee records.
     *
     * @return employees
     * @throws SQLException if the database operation fails
     */
    public List<employee> getEmployees() throws SQLException {
        List<employee> employees = new ArrayList<>();

        String query = "SELECT employee_id, name, position FROM employees ORDER BY employee_id";
        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                employees.add(new employee(
                        results.getInt("employee_id"),
                        results.getString("name"),
                        results.getString("position")));
            }
        }

        return employees;
    }

    /**
     * Retrieves employee choices for cashier selection.
     *
     * @return employee options
     * @throws SQLException if the database operation fails
     */
    public List<EmployeeOption> getEmployeeOptions() throws SQLException {
        List<EmployeeOption> employees = new ArrayList<>();
        String query = "SELECT employee_id, name FROM employees ORDER BY employee_id";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                employees.add(new EmployeeOption(
                        results.getInt("employee_id"),
                        results.getString("name")));
            }
        }

        return employees;
    }

    /**
     * Adds an employee record.
     *
     * @param name display name
     * @param position employee position
     * @throws SQLException if the database operation fails
     */
    public void addEmployee(String name, String position) throws SQLException {
        String query = "INSERT INTO employees (name, position) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, name);
            statement.setString(2, position);
            statement.executeUpdate();
        }
    }
 
    /**
     * Updates an employee name and position.
     *
     * @param id record id
     * @param name display name
     * @param position employee position
     * @throws SQLException if the database operation fails
     */
    public void updateEmployee(int id, String name, String position) throws SQLException {
        String query = "UPDATE employees SET name = ?, position = ? WHERE employee_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, name);
            statement.setString(2, position);
            statement.setInt(3, id);
            statement.executeUpdate();
        }
    }
 
    /**
     * Removes an employee record.
     *
     * @param id record id
     * @throws SQLException if the database operation fails
     */
    public void deleteEmployee(int id) throws SQLException {
        String query = "DELETE FROM employees WHERE employee_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }
    // Employee End

    // Inventory Start
    /**
     * Retrieves inventory records.
     *
     * @return inventory
     * @throws SQLException if the database operation fails
     */
    public List<inventory_item> getInventory() throws SQLException {
        List<inventory_item> inventory = new ArrayList<>();

        String query = "SELECT item_id, name, stock FROM inventory ORDER BY item_id";
        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                inventory.add(new inventory_item(
                        results.getInt("item_id"),
                        results.getString("name"),
                        results.getInt("stock")));
            }
        }

        return inventory;
    }

    /**
     * Adds an inventory item.
     *
     * @param name display name
     * @param stock stock quantity
     * @return the newly created inventory item
     * @throws SQLException if the database operation fails
     */
    public inventory_item insertInventoryItem(String name, int stock) throws SQLException {
        String query = "INSERT INTO inventory (name, stock) VALUES (?, ?) RETURNING item_id";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, name);
            statement.setInt(2, stock);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return new inventory_item(result.getInt("item_id"), name, stock);
            }
        }
    }

    /**
     * Updates the stock quantity for an inventory item.
     *
     * @param id record id
     * @param newStock replacement stock quantity
     * @throws SQLException if the database operation fails
     */
    public void updateInventoryStock(int id, int newStock) throws SQLException {
        String query = "UPDATE inventory SET stock = ? WHERE item_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, newStock);
            statement.setInt(2, id);
            statement.executeUpdate();
        }
    }

    /**
     * Removes an inventory item.
     *
     * @param id record id
     * @throws SQLException if the database operation fails
     */
    public void deleteInventoryItem(int id) throws SQLException {
        String query = "DELETE FROM inventory WHERE item_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }
    // Inventory End

    // Add, edit, and delete drinks and item methods

    /**
     * Adds a drink to the menu and returns its generated id.
     *
     * @param name display name
     * @param category drink category
     * @param price drink price
     * @return generated drink id
     * @throws SQLException if the database operation fails
     */
    public int insertDrink(String name, String category, BigDecimal price) throws SQLException {
        String query = "INSERT INTO drink (name, category, price) VALUES (?, ?, ?) RETURNING drink_id";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, name);
            statement.setString(2, category);
            statement.setBigDecimal(3, price);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getInt("drink_id");
                }
                throw new SQLException("Failed to retrieve new drink ID.");
            }
        }
    }

    /**
     * Updates a drink name, category, and price.
     *
     * @param id record id
     * @param name display name
     * @param category drink category
     * @param price drink price
     * @throws SQLException if the database operation fails
     */
    public void updateDrink(int id, String name, String category, BigDecimal price) throws SQLException {
        String query = "UPDATE drink SET name = ?, category = ?, price = ? WHERE drink_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, name);
            statement.setString(2, category);
            statement.setBigDecimal(3, price);
            statement.setInt(4, id);
            statement.executeUpdate();
        }
    }

    /**
     * Updates only a drink's name and price, preserving its category and recipe.
     *
     * @param id drink id
     * @param name replacement name
     * @param price replacement price
     * @return whether the drink exists and was updated
     * @throws SQLException if the update fails
     */
    public boolean updateDrinkDetails(int id, String name, BigDecimal price) throws SQLException {
        String query = "UPDATE drink SET name = ?, price = ? WHERE drink_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, name);
            statement.setBigDecimal(2, price);
            statement.setInt(3, id);
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Marks a drink sold out or available again, independent of inventory stock.
     *
     * @param id drink id
     * @param soldOut whether the drink should be marked sold out
     * @return whether the drink exists and was updated
     * @throws SQLException if the update fails
     */
    public boolean setDrinkSoldOut(int id, boolean soldOut) throws SQLException {
        String query = "UPDATE drink SET sold_out = ? WHERE drink_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setBoolean(1, soldOut);
            statement.setInt(2, id);
            return statement.executeUpdate() == 1;
        }
    }

    /** Returns the saved recipe, or null if the drink does not exist. */
    public List<Integer> getDrinkRecipe(int drinkId) throws SQLException {
        String sql = "SELECT recipe.item_id FROM drink "
                + "LEFT JOIN drink_ingredient recipe ON recipe.drink_id = drink.drink_id "
                + "WHERE drink.drink_id = ? ORDER BY recipe.item_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, drinkId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) return null;
                List<Integer> recipe = new ArrayList<>();
                do {
                    if (results.getObject("item_id") != null) {
                        recipe.add(results.getInt("item_id"));
                    }
                } while (results.next());
                return recipe;
            }
        }
    }

    /** Saves item details and replaces its recipe atomically; false means missing drink. */
    public boolean updateDrinkWithRecipe(int drinkId, String name, BigDecimal price,
                                         List<Integer> recipe) throws SQLException {
        if (recipe == null || recipe.isEmpty()
                || recipe.stream().anyMatch(id -> id == null || id <= 0)
                || recipe.stream().distinct().count() != recipe.size()) {
            throw new IllegalArgumentException("Select at least one ingredient; ingredient ids must be valid and unique.");
        }
        boolean originalAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            if (!updateDrinkDetails(drinkId, name, price)) {
                connection.rollback();
                return false;
            }
            try (PreparedStatement delete = connection.prepareStatement(
                    "DELETE FROM drink_ingredient WHERE drink_id = ?")) {
                delete.setInt(1, drinkId);
                delete.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO drink_ingredient (drink_id, item_id) VALUES (?, ?)")) {
                for (int itemId : recipe) {
                    insert.setInt(1, drinkId);
                    insert.setInt(2, itemId);
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            connection.commit();
            return true;
        } catch (SQLException | RuntimeException exception) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                exception.addSuppressed(rollbackError);
            }
            throw exception;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    // Add corresponding ingredients with new drink item

    /**
     * Links an inventory ingredient to a drink.
     *
     * @param drinkId drink id
     * @param itemId inventory ingredient id
     * @throws SQLException if the ingredient link cannot be saved
     */
    public void insertDrinkIngredient(int drinkId, int itemId) throws SQLException {
        String sql = "INSERT INTO drink_ingredient (drink_id, item_id) VALUES (?, ?)";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, drinkId);
            stmt.setInt(2, itemId);
            stmt.executeUpdate();
        }
    }

    /**
     * Creates a drink and its ingredient links in one transaction.
     * If any insertion fails, all changes are rolled back.
     *
     * @param name drink name
     * @param category drink category
     * @param price drink price
     * @param itemIds inventory ingredient ids
     * @return generated drink id
     * @throws SQLException if a database operation fails
     * @throws IllegalArgumentException if no ingredients are selected
     */
    public int insertDrinkWithIngredients(
            String name,
            String category,
            BigDecimal price,
            List<Integer> itemIds) throws SQLException {

        if (itemIds == null || itemIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one ingredient.");
        }

        boolean originalAutoCommit = connection.getAutoCommit();

        try {
            connection.setAutoCommit(false);

            int drinkId = insertDrink(name, category, price);

            for (int itemId : itemIds) {
                insertDrinkIngredient(drinkId, itemId);
            }

            connection.commit();
            return drinkId;

        } catch (SQLException | RuntimeException e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
            }
            throw e;

        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    // Add, edit, and delete drinks and item methods end

    /**
     * Retrieves order count and sales total within the past hour.
     *
     * @return sales within past hour
     * @throws SQLException if the database operation fails
     */
    public SalesSummary getSalesWithinPastHour() throws SQLException {
        String query = "SELECT COUNT(DISTINCT order_id) AS order_count, "
                + "COALESCE(SUM(total_price), 0) AS sales_total "
                + "FROM sales_history "
                + "WHERE sale_date >= LOCALTIMESTAMP - INTERVAL '1 hour'";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            results.next();
            return new SalesSummary(results.getInt("order_count"), results.getBigDecimal("sales_total"));
        }
    }

    /**
     * Retrieves hourly sales and tips for every hour on the selected date.
     *
     * @param date report date
     * @return hourly sales
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the report date is null
     */
    public List<HourlySales> getHourlySales(LocalDate date) throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("A report date is required.");
        }

        String query = "SELECT hour.hour, COUNT(DISTINCT sale.order_id) AS order_count, "
                + "COALESCE(SUM(sale.total_price), 0) AS sales_total, "
                + "COALESCE(SUM(sale.tip_amount), 0) AS tips_total "
                + "FROM generate_series(0, 23) AS hour(hour) "
                + "LEFT JOIN sales_history AS sale "
                + "ON sale.sale_date >= ?::date "
                + "AND sale.sale_date < ?::date + INTERVAL '1 day' "
                + "AND EXTRACT(HOUR FROM sale.sale_date)::int = hour.hour "
                + "GROUP BY hour.hour ORDER BY hour.hour";

        List<HourlySales> hourlySales = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, date);
            statement.setObject(2, date);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    hourlySales.add(new HourlySales(
                            results.getInt("hour"),
                            results.getInt("order_count"),
                            results.getBigDecimal("sales_total"),
                            results.getBigDecimal("tips_total")));
                }
            }
        }
        return hourlySales;
    }

    /**
     * Estimates inventory usage over an inclusive date range, counting one unit per linked ingredient per sale.
     *
     * @param start inclusive start date
     * @param end inclusive end date
     * @return inventory usage
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if either date is null or the start date is after the end date
     */
    public List<ProductUsage> getInventoryUsage(LocalDate start, LocalDate end) throws SQLException {
        if (start == null || end == null) {
            throw new IllegalArgumentException("A start and end date are required.");
        }
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("The start date must not be after the end date.");
        }

        String query = "SELECT inventory.item_id, inventory.name, COUNT(*) AS units_used "
                + "FROM sales_history AS sale "
                + "JOIN drink_ingredient ON drink_ingredient.drink_id = sale.drink_id "
                + "JOIN inventory ON inventory.item_id = drink_ingredient.item_id "
                + "WHERE sale.sale_date >= ?::date "
                + "AND sale.sale_date < ?::date + INTERVAL '1 day' "
                + "GROUP BY inventory.item_id, inventory.name "
                + "ORDER BY units_used DESC, inventory.name";

        List<ProductUsage> usage = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, start);
            statement.setObject(2, end);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    usage.add(new ProductUsage(
                            results.getInt("item_id"),
                            results.getString("name"),
                            results.getInt("units_used")));
                }
            }
        }
        return usage;
    }

    /**
     * Retrieves sales for a dataset week numbered from the earliest sale date.
     *
     * @param weekNumber dataset week number from 1 to 52
     * @return weekly sales
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the week number is outside 1 to 52
     */
    public WeeklySales getWeeklySales(int weekNumber) throws SQLException {
        if (weekNumber < 1 || weekNumber > 52) {
            throw new IllegalArgumentException("Week number must be between 1 and 52.");
        }

        String query = "WITH bounds AS ("
                + "SELECT MIN(sale_date::date) AS first_date, MAX(sale_date::date) AS last_date "
                + "FROM sales_history"
                + "), selected AS ("
                + "SELECT ?::int AS week_number"
                + "), week_bounds AS ("
                + "SELECT bounds.first_date, bounds.last_date, selected.week_number, "
                + "bounds.first_date + ((selected.week_number - 1) * 7) AS week_start, "
                + "CASE WHEN selected.week_number = 52 THEN bounds.last_date "
                + "ELSE LEAST(bounds.first_date + (selected.week_number * 7) - 1, bounds.last_date) "
                + "END AS week_end "
                + "FROM bounds CROSS JOIN selected"
                + ") "
                + "SELECT week_bounds.week_number, week_bounds.week_start, week_bounds.week_end, "
                + "COUNT(DISTINCT sale.order_id) AS order_count, "
                + "COALESCE(SUM(sale.total_price), 0) AS sales_total "
                + "FROM week_bounds LEFT JOIN sales_history AS sale "
                + "ON week_bounds.week_start <= week_bounds.week_end "
                + "AND sale.sale_date::date BETWEEN week_bounds.week_start AND week_bounds.week_end "
                + "GROUP BY week_bounds.week_number, week_bounds.week_start, week_bounds.week_end";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, weekNumber);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                java.sql.Date weekStart = results.getDate("week_start");
                java.sql.Date weekEnd = results.getDate("week_end");
                return new WeeklySales(
                        weekNumber,
                        weekStart == null ? null : weekStart.toLocalDate(),
                        weekEnd == null ? null : weekEnd.toLocalDate(),
                        results.getInt("order_count"),
                        results.getBigDecimal("sales_total"));
            }
        }
    }

    /**
     * Retrieves the latest available dataset weeks of sales.
     *
     * @param numberOfWeeks number of weeks from 1 to 52
     * @return recent weekly sales
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the number of weeks is outside 1 to 52
     */
    public List<WeeklySales> getRecentWeeklySales(int numberOfWeeks) throws SQLException {
        if (numberOfWeeks < 1 || numberOfWeeks > 52) {
            throw new IllegalArgumentException("Number of weeks must be between 1 and 52.");
        }

        SalesHistorySummary summary = getSalesHistorySummary();
        int lastWeek = Math.min(summary.getWeeksOfHistory(), 52);
        return getWeeklySalesFrom(Math.max(1, lastWeek - numberOfWeeks + 1), numberOfWeeks);
    }

    /**
     * Retrieves dataset weeks starting at the requested week.
     *
     * @param startWeek first dataset week number from 1 to 52
     * @param numberOfWeeks number of weeks from 1 to 52
     * @return weekly sales starting at the requested week
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the starting week or number of weeks is outside 1 to 52
     */
    public List<WeeklySales> getWeeklySalesFrom(int startWeek, int numberOfWeeks) throws SQLException {
        if (startWeek < 1 || startWeek > 52) {
            throw new IllegalArgumentException("Starting week must be between 1 and 52.");
        }
        if (numberOfWeeks < 1 || numberOfWeeks > 52) {
            throw new IllegalArgumentException("Number of weeks must be between 1 and 52.");
        }

        List<WeeklySales> weeks = new ArrayList<>();
        String query = "WITH bounds AS ("
                + "SELECT MIN(sale_date::date) AS first_date, MAX(sale_date::date) AS last_date "
                + "FROM sales_history"
                + "), weekly AS ("
                + "SELECT LEAST(((sale.sale_date::date - bounds.first_date) / 7) + 1, 52) AS week_number, "
                + "COUNT(DISTINCT sale.order_id) AS order_count, SUM(sale.total_price) AS sales_total "
                + "FROM sales_history AS sale CROSS JOIN bounds "
                + "GROUP BY LEAST(((sale.sale_date::date - bounds.first_date) / 7) + 1, 52)"
                + "), recent_weeks AS ("
                + "SELECT series.week_number, bounds.first_date, bounds.last_date, weekly.order_count, "
                + "weekly.sales_total "
                + "FROM bounds CROSS JOIN generate_series(1, 52) AS series(week_number) "
                + "LEFT JOIN weekly ON weekly.week_number = series.week_number "
                + "WHERE bounds.first_date IS NOT NULL "
                + "AND series.week_number >= ? "
                + "AND bounds.first_date + ((series.week_number - 1) * 7) <= bounds.last_date "
                + "ORDER BY series.week_number LIMIT ?"
                + ") "
                + "SELECT week_number, "
                + "first_date + ((week_number - 1) * 7) AS week_start, "
                + "CASE WHEN week_number = 52 THEN last_date "
                + "ELSE LEAST(first_date + (week_number * 7) - 1, last_date) END AS week_end, "
                + "COALESCE(order_count, 0) AS order_count, "
                + "COALESCE(sales_total, 0) AS sales_total "
                + "FROM recent_weeks ORDER BY week_number";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, startWeek);
            statement.setInt(2, numberOfWeeks);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    weeks.add(new WeeklySales(
                            results.getInt("week_number"),
                            results.getDate("week_start").toLocalDate(),
                            results.getDate("week_end").toLocalDate(),
                            results.getInt("order_count"),
                            results.getBigDecimal("sales_total")));
                }
            }
        }
        return weeks;
    }

    /**
     * Retrieves daily totals ending on the latest sale date, including days without sales.
     *
     * @param numberOfDays number of days ending on the latest sale date, from 1 to 90
     * @return recent daily sales
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the number of days is outside 1 to 90
     */
    public List<DailySales> getRecentDailySales(int numberOfDays) throws SQLException {
        if (numberOfDays < 1 || numberOfDays > 90) {
            throw new IllegalArgumentException("Number of days must be between 1 and 90.");
        }

        List<DailySales> days = new ArrayList<>();
        String query = "WITH bounds AS ("
                + "SELECT MAX(sale_date::date) AS last_date FROM sales_history"
                + "), daily AS ("
                + "SELECT sale_date::date AS sale_day, COUNT(DISTINCT order_id) AS order_count, "
                + "SUM(total_price) AS sales_total "
                + "FROM sales_history GROUP BY sale_date::date"
                + "), recent_days AS ("
                + "SELECT bounds.last_date - (series.day_offset * INTERVAL '1 day') AS sale_day "
                + "FROM bounds CROSS JOIN generate_series(0, ? - 1) AS series(day_offset) "
                + "WHERE bounds.last_date IS NOT NULL"
                + ") "
                + "SELECT recent_days.sale_day::date AS sale_day, "
                + "COALESCE(daily.order_count, 0) AS order_count, "
                + "COALESCE(daily.sales_total, 0) AS sales_total "
                + "FROM recent_days LEFT JOIN daily ON daily.sale_day = recent_days.sale_day::date "
                + "ORDER BY recent_days.sale_day";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, numberOfDays);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    days.add(new DailySales(
                            results.getDate("sale_day").toLocalDate(),
                            results.getInt("order_count"),
                            results.getBigDecimal("sales_total")));
                }
            }
        }
        return days;
    }

    /**
     * Retrieves drinks ranked by order count.
     *
     * @param limit maximum number of drinks to return
     * @return top selling drinks
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the limit is less than 1
     */
    public List<TopSellingDrink> getTopSellingDrinks(int limit) throws SQLException {
        if (limit < 1) {
            throw new IllegalArgumentException("Limit must be positive.");
        }

        List<TopSellingDrink> drinks = new ArrayList<>();
        String query = "SELECT drink.name, COUNT(*) AS order_count, "
                + "SUM(sale.total_price) AS sales_total "
                + "FROM sales_history AS sale "
                + "JOIN drink ON drink.drink_id = sale.drink_id "
                + "GROUP BY drink.drink_id, drink.name "
                + "ORDER BY order_count DESC, sales_total DESC, drink.name "
                + "LIMIT ?";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, limit);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    drinks.add(new TopSellingDrink(
                            results.getString("name"),
                            results.getInt("order_count"),
                            results.getBigDecimal("sales_total")));
                }
            }
        }
        return drinks;
    }

    /**
     * Retrieves drink sales over an inclusive date range.
     *
     * @param start inclusive start date
     * @param end inclusive end date
     * @return sales by item
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if either date is null or the start date is after the end date
     */
    public List<TopSellingDrink> getSalesByItem(LocalDate start, LocalDate end) throws SQLException {
        if (start == null || end == null) {
            throw new IllegalArgumentException("A start date and end date are required.");
        }
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("The end date cannot be before the start date.");
        }

        List<TopSellingDrink> drinks = new ArrayList<>();
        String query = "SELECT drink.name, COUNT(DISTINCT sale.order_id) AS order_count, "
                + "SUM(sale.total_price) AS sales_total "
                + "FROM sales_history AS sale "
                + "JOIN drink ON drink.drink_id = sale.drink_id "
                + "WHERE sale.sale_date >= ?::date "
                + "AND sale.sale_date < ?::date + INTERVAL '1 day' "
                + "GROUP BY drink.drink_id, drink.name "
                + "ORDER BY order_count DESC, sales_total DESC, drink.name";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, start);
            statement.setObject(2, end);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    drinks.add(new TopSellingDrink(
                            results.getString("name"),
                            results.getInt("order_count"),
                            results.getBigDecimal("sales_total")));
                }
            }
        }
        return drinks;
    }

    /**
     * Retrieves all dates tied for the highest daily sales total.
     *
     * @return peak sales days
     * @throws SQLException if the database operation fails
     */
    public List<PeakSalesDay> getPeakSalesDays() throws SQLException {
        List<PeakSalesDay> peakDays = new ArrayList<>();
        String query = "WITH daily_sales AS ("
                + "SELECT sale_date::date AS sale_day, SUM(total_price) AS day_total "
                + "FROM sales_history GROUP BY sale_date::date"
                + "), peak AS ("
                + "SELECT MAX(day_total) AS peak_total FROM daily_sales"
                + ") "
                + "SELECT daily_sales.sale_day, daily_sales.day_total "
                + "FROM daily_sales JOIN peak ON daily_sales.day_total = peak.peak_total "
                + "ORDER BY daily_sales.sale_day";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                peakDays.add(new PeakSalesDay(
                        results.getDate("sale_day").toLocalDate(),
                        results.getBigDecimal("day_total")));
            }
        }

        return peakDays;
    }

    /**
     * Retrieves inventory items whose stock is below their minimum.
     *
     * @return restock report
     * @throws SQLException if the database operation fails
     */
    public List<RestockItem> getRestockReport() throws SQLException {
        List<RestockItem> items = new ArrayList<>();
        String query = "SELECT name, stock, min_stock, min_stock - stock AS amount_needed "
                + "FROM inventory "
                + "WHERE stock < min_stock "
                + "ORDER BY amount_needed DESC, name";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                items.add(new RestockItem(
                        results.getString("name"),
                        results.getInt("stock"),
                        results.getInt("min_stock"),
                        results.getInt("amount_needed")));
            }
        }
        return items;
    }

    /**
     * Result of creating an order (SCRUM-182).
     *
     * @param orderId the real, never-reused order id — used for lookups and the
     *        Kitchen Display's complete-order action
     * @param dailyNumber the short ticket number shown to customers and staff,
     *        which resets to 1 at the start of each business day
     */
    public record CreatedOrder(int orderId, int dailyNumber, LoyaltyResult loyalty) {
    }

    /**
     * Points activity on an order placed by a signed-in loyalty customer (SCRUM-160, SCRUM-161).
     *
     * @param pointsEarned points added by this order
     * @param pointsRedeemed points spent on a reward in this order
     * @param pointsBalance spendable balance after the order
     * @param lifetimePoints lifetime points after the order
     */
    public record LoyaltyResult(int pointsEarned, int pointsRedeemed, int pointsBalance, int lifetimePoints) {
    }

    /** A customer's loyalty account (SCRUM-159). */
    public record LoyaltyAccount(String email, String name, int points, int lifetimePoints, int visits) {
    }

    /**
     * Creates the loyalty account for a Google-signed-in customer, or updates the
     * stored name on an existing one. Points are never reset by signing in.
     *
     * @param email the customer's Google email (stored lowercased)
     * @param name display name from Google, may be null
     * @return the customer's account
     * @throws SQLException if the database operation fails
     */
    public LoyaltyAccount upsertLoyaltyAccount(String email, String name) throws SQLException {
        String query = "INSERT INTO loyalty_account (email, name) VALUES (?, ?) "
                + "ON CONFLICT (email) DO UPDATE SET name = COALESCE(EXCLUDED.name, loyalty_account.name) "
                + "RETURNING email, name, points, lifetime_points, visits";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, email.toLowerCase(Locale.ROOT));
            statement.setString(2, name);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return readLoyaltyAccount(results);
            }
        }
    }

    /**
     * Retrieves a customer's loyalty account.
     *
     * @param email the customer's Google email
     * @return the account, or null if none exists
     * @throws SQLException if the database operation fails
     */
    public LoyaltyAccount getLoyaltyAccount(String email) throws SQLException {
        String query = "SELECT email, name, points, lifetime_points, visits FROM loyalty_account WHERE email = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, email.toLowerCase(Locale.ROOT));
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? readLoyaltyAccount(results) : null;
            }
        }
    }

    private static LoyaltyAccount readLoyaltyAccount(ResultSet results) throws SQLException {
        return new LoyaltyAccount(
                results.getString("email"),
                results.getString("name"),
                results.getInt("points"),
                results.getInt("lifetime_points"),
                results.getInt("visits"));
    }

    /**
     * Saves one checkout as a single order in one transaction.
     * Each drink becomes its own sales_history row sharing the same order id,
     * and each topping is saved as a sale_topping row. Required inventory is
     * deducted in the same transaction. Insufficient stock or any failure
     * rolls back both inventory deductions and sales inserts.
     * The order's row in the orders table (SCRUM-24) is created first; it
     * supplies the order id and is what the Kitchen Display lists as a ticket.
     *
     * @param employeeId cashier employee id, or null for a self-serve kiosk order
     * @param source where the order was placed: "cashier" or "kiosk"
     * @param paymentMethod "card", "cash", or "gift_card"; null when not recorded (SCRUM-93)
     * @param tipAmount order tip, stored on the order's first sales_history row so
     *                  summing tip_amount counts it once
     * @param taxAmount sales tax on the order subtotal (SCRUM-137), stored the same way as tipAmount
     * @param sales drinks in the order
     * @param loyaltyEmail signed-in loyalty customer's email, or null for no loyalty activity
     * @param redeemReward true to spend {@link Loyalty#REWARD_COST} points; the caller has
     *                     already made the rewarded drink's price zero in sales
     * @return the generated order id, its short daily ticket number (SCRUM-182), and
     *         any loyalty points activity
     * @throws SQLException if the database operation fails or a selected record no longer exists
     * @throws IllegalArgumentException if the order is empty or contains invalid values
     */
    public CreatedOrder insertOrder(Integer employeeId, String source, String paymentMethod,
                           java.math.BigDecimal tipAmount, java.math.BigDecimal taxAmount, List<SaleItem> sales,
                           String loyaltyEmail, boolean redeemReward)
            throws SQLException {
        if (redeemReward && loyaltyEmail == null) {
            throw new IllegalArgumentException("Sign in to your rewards account to redeem a free drink.");
        }
        if (!"cashier".equals(source) && !"kiosk".equals(source)) {
            throw new IllegalArgumentException("Order source must be 'cashier' or 'kiosk'.");
        }
        if (sales == null || sales.isEmpty()) {
            throw new IllegalArgumentException("An order needs at least one drink.");
        }
        if (tipAmount == null || tipAmount.signum() < 0) {
            throw new IllegalArgumentException("Tip can't be negative.");
        }
        if (taxAmount == null || taxAmount.signum() < 0) {
            throw new IllegalArgumentException("Tax can't be negative.");
        }
        for (SaleItem sale : sales) {
            if (sale == null) {
                throw new IllegalArgumentException("A sale item is required.");
            }
            validateSaleValues(employeeId, sale);
        }
        boolean originalAutoCommit = connection.getAutoCommit();

        try {
            connection.setAutoCommit(false);
            for (SaleItem sale : sales) {
                validateSaleExists(employeeId, sale);
            }

            deductInventory(calculateInventoryRequirements(sales));

            // A short, easy-to-remember ticket number that resets to 1 each business day,
            // for customers and staff — orders.order_id (below) stays the real, never-reused
            // primary/join key (SCRUM-182). The upsert is atomic, so concurrent Cashier and
            // Kiosk checkouts can't be handed the same number.
            int dailyNumber;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO daily_order_counter (business_date, next_number) VALUES (CURRENT_DATE, 1) "
                    + "ON CONFLICT (business_date) "
                    + "DO UPDATE SET next_number = daily_order_counter.next_number + 1 "
                    + "RETURNING next_number")) {
                try (ResultSet results = statement.executeQuery()) {
                    results.next();
                    dailyNumber = results.getInt("next_number");
                }
            }

            // The orders row draws its id from sales_order_id_seq and starts active
            // (completed_at NULL), so it appears on the Kitchen Display once committed.
            int orderId;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO orders (source, payment_method, daily_number) VALUES (?, ?, ?) "
                    + "RETURNING order_id")) {
                statement.setString(1, source);
                statement.setString(2, paymentMethod);
                statement.setInt(3, dailyNumber);
                try (ResultSet results = statement.executeQuery()) {
                    results.next();
                    orderId = results.getInt("order_id");
                }
            }

            String saleQuery = "INSERT INTO sales_history "
                    + "(order_id, employee_id, customer_id, sale_date, drink_id, ice_level_id, sweetness_id, "
                    + "topping_id, drink_price, topping_price, tip_amount, tax_amount) "
                    + "VALUES (?, ?, NULL, date_trunc('second', CURRENT_TIMESTAMP), ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "RETURNING sale_id";
            String toppingQuery = "INSERT INTO sale_topping (sale_id, topping_id, topping_price) "
                    + "VALUES (?, ?, ?)";
            try (PreparedStatement saleStatement = connection.prepareStatement(saleQuery);
                 PreparedStatement toppingStatement = connection.prepareStatement(toppingQuery)) {
                boolean firstSale = true;
                for (SaleItem sale : sales) {
                    saleStatement.setInt(1, orderId);
                    if (employeeId == null) {
                        saleStatement.setNull(2, java.sql.Types.INTEGER);
                    } else {
                        saleStatement.setInt(2, employeeId);
                    }
                    saleStatement.setInt(3, sale.getDrinkId());
                    saleStatement.setInt(4, sale.getIceLevelId());
                    saleStatement.setInt(5, sale.getSweetnessId());
                    // Legacy column: first topping only. sale_topping has the full list.
                    if (sale.getToppingIds().isEmpty()) {
                        saleStatement.setNull(6, java.sql.Types.INTEGER);
                    } else {
                        saleStatement.setInt(6, sale.getToppingIds().get(0));
                    }
                    saleStatement.setBigDecimal(7, sale.getDrinkPrice());
                    saleStatement.setBigDecimal(8, sale.getToppingTotal());
                    // The tip and tax belong to the whole order, so only the first drink row carries them.
                    saleStatement.setBigDecimal(9, firstSale ? tipAmount : java.math.BigDecimal.ZERO);
                    saleStatement.setBigDecimal(10, firstSale ? taxAmount : java.math.BigDecimal.ZERO);
                    firstSale = false;

                    int saleId;
                    try (ResultSet results = saleStatement.executeQuery()) {
                        results.next();
                        saleId = results.getInt("sale_id");
                    }

                    for (int i = 0; i < sale.getToppingIds().size(); i++) {
                        toppingStatement.setInt(1, saleId);
                        toppingStatement.setInt(2, sale.getToppingIds().get(i));
                        toppingStatement.setBigDecimal(3, sale.getToppingPrices().get(i));
                        toppingStatement.executeUpdate();
                    }
                }
            }
            LoyaltyResult loyalty = loyaltyEmail == null
                    ? null : applyLoyalty(orderId, loyaltyEmail, redeemReward, sales);
            connection.commit();
            return new CreatedOrder(orderId, dailyNumber, loyalty);
        } catch (SQLException | RuntimeException exception) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    /**
     * Spends and earns loyalty points for an order inside insertOrder's transaction.
     * The account row is locked first, so two checkouts can't spend the same points:
     * the second waits, then sees the lower balance and is rejected.
     */
    private LoyaltyResult applyLoyalty(int orderId, String email, boolean redeemReward, List<SaleItem> sales)
            throws SQLException {
        String lowerEmail = email.toLowerCase(Locale.ROOT);
        int points;
        int lifetimePoints;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT points, lifetime_points FROM loyalty_account WHERE email = ? FOR UPDATE")) {
            statement.setString(1, lowerEmail);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new IllegalArgumentException("Your rewards account wasn't found. Please sign in again.");
                }
                points = results.getInt("points");
                lifetimePoints = results.getInt("lifetime_points");
            }
        }

        int redeemed = redeemReward ? Loyalty.REWARD_COST : 0;
        if (points < redeemed) {
            throw new IllegalArgumentException("You don't have enough points for a free drink yet.");
        }

        java.math.BigDecimal subtotal = java.math.BigDecimal.ZERO;
        for (SaleItem sale : sales) {
            subtotal = subtotal.add(sale.getDrinkPrice()).add(sale.getToppingTotal());
        }
        long subtotalCents = subtotal.movePointRight(2).setScale(0, java.math.RoundingMode.DOWN).longValue();
        int earned = Loyalty.pointsEarned(subtotalCents, lifetimePoints);

        int balance;
        int lifetime;
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE loyalty_account SET points = points - ? + ?, lifetime_points = lifetime_points + ?, "
                + "visits = visits + 1, last_order_at = date_trunc('second', CURRENT_TIMESTAMP) "
                + "WHERE email = ? RETURNING points, lifetime_points")) {
            statement.setInt(1, redeemed);
            statement.setInt(2, earned);
            statement.setInt(3, earned);
            statement.setString(4, lowerEmail);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                balance = results.getInt("points");
                lifetime = results.getInt("lifetime_points");
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE orders SET loyalty_email = ?, points_earned = ?, points_redeemed = ? WHERE order_id = ?")) {
            statement.setString(1, lowerEmail);
            statement.setInt(2, earned);
            statement.setInt(3, redeemed);
            statement.setInt(4, orderId);
            statement.executeUpdate();
        }
        return new LoyaltyResult(earned, redeemed, balance, lifetime);
    }

    /**
     * Totals whole servings needed by all drinks, including recipe supplies,
     * additional toppings, and non-null sweetness and ice inventory links.
     * A topping added to a recipe that already includes it uses an extra unit.
     *
     * @param sales validated drinks in the order
     * @return inventory ids and required units, ordered by inventory id
     * @throws SQLException if inventory requirements cannot be retrieved
     */
    private Map<Integer, Integer> calculateInventoryRequirements(List<SaleItem> sales) throws SQLException {
        Map<Integer, Integer> requirements = new TreeMap<>();
        String query = "SELECT item_id FROM drink_ingredient WHERE drink_id = ? "
                + "UNION ALL SELECT item_id FROM topping WHERE topping_id = ANY(?) "
                + "UNION ALL SELECT item_id FROM sweetness WHERE sweetness_id = ? AND item_id IS NOT NULL "
                + "UNION ALL SELECT item_id FROM ice_level WHERE ice_level_id = ? AND item_id IS NOT NULL";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            for (SaleItem sale : sales) {
                statement.setInt(1, sale.getDrinkId());
                java.sql.Array toppingIds = connection.createArrayOf("integer", sale.getToppingIds().toArray());
                try {
                    statement.setArray(2, toppingIds);
                    statement.setInt(3, sale.getSweetnessId());
                    statement.setInt(4, sale.getIceLevelId());
                    try (ResultSet results = statement.executeQuery()) {
                        while (results.next()) {
                            requirements.merge(results.getInt("item_id"), 1, Math::addExact);
                        }
                    }
                } finally {
                    toppingIds.free();
                }
            }
        }
        return requirements;
    }

    /**
     * Deducts aggregated requirements in a consistent order. Conditional updates
     * prevent concurrent checkouts from consuming the same remaining stock.
     * The caller owns the transaction and rolls back on failure.
     *
     * @param requirements inventory ids and required whole servings
     * @throws SQLException if an item is missing, has insufficient stock, or an update fails
     */
    private void deductInventory(Map<Integer, Integer> requirements) throws SQLException {
        String query = "UPDATE inventory SET stock = stock - ? WHERE item_id = ? AND stock >= ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            for (Map.Entry<Integer, Integer> entry : new TreeMap<>(requirements).entrySet()) {
                statement.setInt(1, entry.getValue());
                statement.setInt(2, entry.getKey());
                statement.setInt(3, entry.getValue());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Insufficient stock or missing inventory item " + entry.getKey()
                            + "; this order requires " + entry.getValue() + " units. Order was not saved.");
                }
            }
        }
    }

    /**
     * Validates cashier and customization ids, prices, and optional topping values.
     *
     * @param employeeId cashier employee id, or null for a self-serve kiosk order
     * @param sale single-drink sale details
     * @throws IllegalArgumentException if ids or prices are invalid
     */
    private void validateSaleValues(Integer employeeId, SaleItem sale) {
        if (employeeId != null && employeeId <= 0) {
            throw new IllegalArgumentException("Select a valid cashier before checkout.");
        }

        boolean toppingsValid = sale.getToppingIds().size() == sale.getToppingPrices().size()
                && sale.getToppingIds().size() == new java.util.HashSet<>(sale.getToppingIds()).size();
        for (int i = 0; toppingsValid && i < sale.getToppingIds().size(); i++) {
            Integer id = sale.getToppingIds().get(i);
            BigDecimal price = sale.getToppingPrices().get(i);
            if (id == null || id <= 0 || price == null || price.signum() < 0) {
                toppingsValid = false;
            }
        }

        if (sale.getDrinkId() <= 0
                || sale.getIceLevelId() <= 0
                || sale.getSweetnessId() <= 0
                || sale.getDrinkPrice() == null
                || sale.getDrinkPrice().signum() < 0
                || !toppingsValid) {
            throw new IllegalArgumentException(
                    "Each drink must have a valid drink, customization, toppings, and prices.");
        }
    }

    /**
     * Checks that the cashier, drink, and selected customization records still exist.
     *
     * @param employeeId cashier employee id, or null for a self-serve kiosk order
     * @param sale single-drink sale details
     * @throws SQLException if the database operation fails or a record no longer exists
     */
    private void validateSaleExists(Integer employeeId, SaleItem sale) throws SQLException {
        String query = "SELECT "
                + "EXISTS (SELECT 1 FROM employees WHERE employee_id = ?) AS employee_exists, "
                + "EXISTS (SELECT 1 FROM drink WHERE drink_id = ?) AS drink_exists, "
                + "EXISTS (SELECT 1 FROM ice_level WHERE ice_level_id = ?) AS ice_exists, "
                + "EXISTS (SELECT 1 FROM sweetness WHERE sweetness_id = ?) AS sweetness_exists, "
                + "(SELECT COUNT(*) FROM topping WHERE topping_id = ANY(?)) AS toppings_found";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            // A kiosk order has no employeeId to look up; -1 never matches a real row,
            // and employeeOk below treats null as already valid.
            statement.setInt(1, employeeId == null ? -1 : employeeId);
            statement.setInt(2, sale.getDrinkId());
            statement.setInt(3, sale.getIceLevelId());
            statement.setInt(4, sale.getSweetnessId());
            statement.setArray(5, connection.createArrayOf("integer", sale.getToppingIds().toArray()));

            try (ResultSet results = statement.executeQuery()) {
                results.next();
                boolean employeeOk = employeeId == null || results.getBoolean("employee_exists");
                if (!employeeOk
                        || !results.getBoolean("drink_exists")
                        || !results.getBoolean("ice_exists")
                        || !results.getBoolean("sweetness_exists")
                        || results.getInt("toppings_found") != sale.getToppingIds().size()) {
                    throw new SQLException(
                            "Checkout validation failed: a cashier, drink, customization, or topping "
                                    + "is no longer available in the database.");
                }
            }
        }
    }

    /**
     * Retrieves Kitchen Display tickets (SCRUM-24): either every open order,
     * oldest first, or the orders completed today, newest first. Each order
     * lists its drinks with their customizations; toppings are collected per
     * drink in SQL so the query returns one row per drink.
     *
     * @param completed true for today's completed orders, false for open orders
     * @return orders with their drinks, in display order
     * @throws SQLException if the database operation fails
     */
    public List<KitchenOrder> getKitchenOrders(boolean completed) throws SQLException {
        // Both filters are fixed SQL chosen by the boolean, never built from request text.
        // The completed filter is a date range so idx_orders_completed can be used.
        String filter = completed
                ? "WHERE o.completed_at >= CURRENT_DATE AND o.completed_at < CURRENT_DATE + 1 "
                : "WHERE o.completed_at IS NULL ";
        String order = completed
                ? "ORDER BY o.completed_at DESC, o.order_id DESC, s.sale_id"
                : "ORDER BY o.created_at, o.order_id, s.sale_id";
        String query = "SELECT o.order_id, o.daily_number, o.source, o.created_at, o.completed_at, "
                + "EXTRACT(EPOCH FROM (LOCALTIMESTAMP - o.created_at))::int AS age_seconds, "
                + "EXTRACT(EPOCH FROM (LOCALTIMESTAMP - o.completed_at))::int AS completed_age_seconds, "
                + "s.sale_id, s.drink_id, d.name AS drink, d.category, sw.percent AS sweetness, i.name AS ice, "
                + "COALESCE(array_agg(tp.name ORDER BY tp.name) FILTER (WHERE tp.name IS NOT NULL), "
                + "'{}') AS toppings, "
                // Linked ingredients, for drinks without a written recipe in kitchen-recipes.js (SCRUM-94).
                + "ARRAY(SELECT inv.name FROM drink_ingredient di JOIN inventory inv ON inv.item_id = di.item_id "
                + "WHERE di.drink_id = s.drink_id ORDER BY inv.item_id) AS ingredients "
                + "FROM orders o "
                + "JOIN sales_history s ON s.order_id = o.order_id "
                + "JOIN drink d ON d.drink_id = s.drink_id "
                + "JOIN sweetness sw ON sw.sweetness_id = s.sweetness_id "
                + "JOIN ice_level i ON i.ice_level_id = s.ice_level_id "
                + "LEFT JOIN sale_topping st ON st.sale_id = s.sale_id "
                + "LEFT JOIN topping tp ON tp.topping_id = st.topping_id "
                + filter
                + "GROUP BY o.order_id, s.sale_id, d.name, d.category, sw.percent, i.name "
                + order;

        // Rows arrive one per drink, already sorted; group them into orders in that order.
        Map<Integer, KitchenOrder> orders = new java.util.LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                int orderId = results.getInt("order_id");
                KitchenOrder ticket = orders.get(orderId);
                if (ticket == null) {
                    java.sql.Timestamp completedAt = results.getTimestamp("completed_at");
                    int completedAgeSeconds = results.getInt("completed_age_seconds");
                    int dailyNumber = results.getInt("daily_number");
                    ticket = new KitchenOrder(
                            orderId,
                            results.wasNull() ? null : dailyNumber,
                            results.getString("source"),
                            results.getTimestamp("created_at").toLocalDateTime().toString(),
                            completedAt == null ? null : completedAt.toLocalDateTime().toString(),
                            results.getInt("age_seconds"),
                            completedAt == null ? null : completedAgeSeconds,
                            new ArrayList<>());
                    orders.put(orderId, ticket);
                }
                String[] toppings = (String[]) results.getArray("toppings").getArray();
                String[] ingredients = (String[]) results.getArray("ingredients").getArray();
                ticket.items().add(new KitchenItem(
                        results.getInt("sale_id"),
                        results.getInt("drink_id"),
                        results.getString("drink"),
                        results.getString("category"),
                        results.getInt("sweetness"),
                        results.getString("ice"),
                        List.of(toppings),
                        List.of(ingredients)));
            }
        }
        return new ArrayList<>(orders.values());
    }

    /** How long a completed order stays on the Pending Orders screen, flagged as ready (SCRUM-165). */
    public static final int READY_DISPLAY_SECONDS = 15;

    /**
     * Retrieves the customer-facing Pending Orders queue (SCRUM-164, SCRUM-165):
     * every open order, plus orders completed within the last
     * {@link #READY_DISPLAY_SECONDS} seconds so customers see them flagged as
     * ready before they drop off. Oldest first, which is the order the kitchen
     * works through them. Each order lists its drinks; internal ids and the
     * order source are not returned since this feeds a public screen.
     *
     * @return orders to show, oldest first
     * @throws SQLException if the database operation fails
     */
    public List<PendingOrder> getPendingOrders() throws SQLException {
        // Ages are measured by the database so the screen's clock never matters.
        String query = "SELECT o.order_id, o.daily_number, o.completed_at, "
                + "EXTRACT(EPOCH FROM (LOCALTIMESTAMP - o.created_at))::int AS age_seconds, "
                + "(" + READY_DISPLAY_SECONDS + " - EXTRACT(EPOCH FROM (LOCALTIMESTAMP - o.completed_at)))::int "
                + "AS ready_seconds_left, "
                + "s.sale_id, d.name AS drink, sw.percent AS sweetness, i.name AS ice, "
                + "COALESCE(array_agg(tp.name ORDER BY tp.name) FILTER (WHERE tp.name IS NOT NULL), "
                + "'{}') AS toppings "
                + "FROM orders o "
                + "JOIN sales_history s ON s.order_id = o.order_id "
                + "JOIN drink d ON d.drink_id = s.drink_id "
                + "JOIN sweetness sw ON sw.sweetness_id = s.sweetness_id "
                + "JOIN ice_level i ON i.ice_level_id = s.ice_level_id "
                + "LEFT JOIN sale_topping st ON st.sale_id = s.sale_id "
                + "LEFT JOIN topping tp ON tp.topping_id = st.topping_id "
                + "WHERE o.completed_at IS NULL "
                + "OR EXTRACT(EPOCH FROM (LOCALTIMESTAMP - o.completed_at)) < " + READY_DISPLAY_SECONDS + " "
                + "GROUP BY o.order_id, s.sale_id, d.name, sw.percent, i.name "
                + "ORDER BY o.created_at, o.order_id, s.sale_id";

        Map<Integer, PendingOrder> orders = new java.util.LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                int orderId = results.getInt("order_id");
                PendingOrder order = orders.get(orderId);
                if (order == null) {
                    int dailyNumber = results.getInt("daily_number");
                    // Same fallback as the Kitchen Display for historical orders without a daily number.
                    int number = results.wasNull() ? orderId : dailyNumber;
                    boolean ready = results.getTimestamp("completed_at") != null;
                    // Truncation can round the last moment down to 0 or below; keep it at least 1 while shown.
                    Integer secondsLeft = ready ? Math.max(1, results.getInt("ready_seconds_left")) : null;
                    order = new PendingOrder(number, results.getInt("age_seconds"), secondsLeft, new ArrayList<>());
                    orders.put(orderId, order);
                }
                order.items().add(new PendingItem(
                        results.getString("drink"),
                        results.getInt("sweetness"),
                        results.getString("ice"),
                        List.of((String[]) results.getArray("toppings").getArray())));
            }
        }
        return new ArrayList<>(orders.values());
    }

    /**
     * Marks an order complete on the Kitchen Display (SCRUM-26). Completing an
     * order that is already complete is allowed and leaves its original
     * completion time unchanged, so a double tap or a second kitchen screen
     * is harmless.
     *
     * @param orderId order id
     * @return true if the order exists (now or already complete); false if there is no such order
     * @throws SQLException if the database operation fails
     */
    public boolean completeKitchenOrder(int orderId) throws SQLException {
        String query = "UPDATE orders SET completed_at = date_trunc('second', CURRENT_TIMESTAMP) "
                + "WHERE order_id = ? AND completed_at IS NULL";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, orderId);
            if (statement.executeUpdate() > 0) {
                return true;
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM orders WHERE order_id = ?")) {
            statement.setInt(1, orderId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next();
            }
        }
    }

    /**
     * Retrieves sales history coverage, totals, and menu item count.
     *
     * @return sales history summary
     * @throws SQLException if the database operation fails
     */
    public SalesHistorySummary getSalesHistorySummary() throws SQLException {
        String query = "WITH history AS ("
                + "SELECT MIN(sale_date::date) AS first_date, MAX(sale_date::date) AS last_date "
                + "FROM sales_history"
                + ") "
                + "SELECT history.first_date, history.last_date, "
                + "CASE WHEN history.first_date IS NULL THEN 0 "
                + "ELSE CEIL((history.last_date - history.first_date + 1) / 7.0)::int "
                + "END AS weeks_of_history, "
                + "(SELECT COUNT(DISTINCT order_id) FROM sales_history) AS total_orders, "
                + "COALESCE((SELECT SUM(total_price) FROM sales_history), 0) AS total_sales, "
                + "(SELECT COUNT(*) FROM drink) AS total_menu_items "
                + "FROM history";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet results = statement.executeQuery()) {
            results.next();
            java.sql.Date firstDate = results.getDate("first_date");
            java.sql.Date lastDate = results.getDate("last_date");
            return new SalesHistorySummary(
                    firstDate == null ? null : firstDate.toLocalDate(),
                    lastDate == null ? null : lastDate.toLocalDate(),
                    results.getInt("weeks_of_history"),
                    results.getInt("total_orders"),
                    results.getBigDecimal("total_sales"),
                    results.getInt("total_menu_items"));
        }
    }

    /**
     * Closes the database connection.
     *
     * @throws SQLException if the database operation fails
     */
    @Override
    public void close() throws SQLException {
        connection.close();
    }

    /**
     * One Kitchen Display ticket. Timestamps are ISO-8601 local date-time
     * strings; ageSeconds is measured by the database so the ticket timer
     * doesn't depend on the kitchen screen's clock.
     *
     * @param orderId order id; internal only, used for the complete-order action
     * @param dailyNumber short ticket number shown to customers and staff (SCRUM-182),
     *        resetting each business day; null for historical orders placed before it existed
     * @param source "cashier" or "kiosk"
     * @param createdAt when the order was placed
     * @param completedAt when the kitchen completed it, or null while open
     * @param ageSeconds seconds since the order was placed, as of the query
     * @param completedAgeSeconds seconds since the order was completed, as of the
     *        query, or null while open
     * @param items drinks in the order, in the order they were rung up
     */
    public record KitchenOrder(int orderId, Integer dailyNumber, String source, String createdAt, String completedAt,
                               int ageSeconds, Integer completedAgeSeconds, List<KitchenItem> items) {
    }

    /**
     * One order on the public Pending Orders screen (SCRUM-164, SCRUM-165).
     *
     * @param number the ticket number customers see (daily number, or order id for historical orders)
     * @param ageSeconds seconds since the order was placed, as measured by the database
     * @param readySecondsLeft null while the order is pending; once the kitchen completes it,
     *        how many seconds it should stay on screen flagged as ready
     * @param items the order's drinks
     */
    public record PendingOrder(int number, int ageSeconds, Integer readySecondsLeft, List<PendingItem> items) {
    }

    /**
     * One drink on the Pending Orders screen.
     *
     * @param drink drink name
     * @param sweetness sweetness percent
     * @param ice ice level name
     * @param toppings extra toppings, alphabetical; empty when none
     */
    public record PendingItem(String drink, int sweetness, String ice, List<String> toppings) {
    }

    /**
     * One drink on a Kitchen Display ticket, with its customizations.
     *
     * @param saleId sales_history row id
     * @param drinkId drink id, used to look up recipes
     * @param drink drink name
     * @param category menu category, used for drinks without a written recipe
     * @param sweetness sweetness percent
     * @param ice ice level name
     * @param toppings extra topping names the customer added, alphabetical; empty when none
     * @param ingredients the drink's linked inventory ingredients (including packaging),
     *        used for drinks without a written recipe in kitchen-recipes.js (SCRUM-94)
     */
    public record KitchenItem(int saleId, int drinkId, String drink, String category, int sweetness,
                              String ice, List<String> toppings, List<String> ingredients) {
    }

    /**
     * Employee id and display name used for cashier selection.
     */
    public static final class EmployeeOption {
        /**
         * Record id.
         */
        private final int id;
        /**
         * Display name.
         */
        private final String name;

        /**
         * Creates an employee option record.
         *
         * @param id record id
         * @param name display name
         */
        public EmployeeOption(int id, String name) {
            this.id = id;
            this.name = name;
        }

        /**
         * Returns the id.
         *
         * @return id
         */
        public int getId() {
            return id;
        }

        /**
         * Returns the employee name for display.
         *
         * @return employee display name
         */
        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * Drink customization and prices used to save a single-drink sale.
     */
    public static final class SaleItem {
        /**
         * Drink id.
         */
        private final int drinkId;
        /**
         * Ice level id.
         */
        private final int iceLevelId;
        /**
         * Sweetness id.
         */
        private final int sweetnessId;
        /**
         * Topping ids, paired by index with topping prices.
         */
        private final List<Integer> toppingIds;
        /**
         * Drink price.
         */
        private final java.math.BigDecimal drinkPrice;
        /**
         * Topping prices, paired by index with topping ids.
         */
        private final List<java.math.BigDecimal> toppingPrices;

        /**
         * Creates a sale item record. Topping ids and prices are paired by index;
         * null or empty lists mean no toppings.
         *
         * @param drinkId drink id
         * @param iceLevelId ice level id
         * @param sweetnessId sweetness id
         * @param toppingIds topping ids
         * @param drinkPrice drink price
         * @param toppingPrices topping prices
         */
        public SaleItem(
                int drinkId,
                int iceLevelId,
                int sweetnessId,
                List<Integer> toppingIds,
                java.math.BigDecimal drinkPrice,
                List<java.math.BigDecimal> toppingPrices) {
            this.drinkId = drinkId;
            this.iceLevelId = iceLevelId;
            this.sweetnessId = sweetnessId;
            this.toppingIds = toppingIds == null ? List.of() : List.copyOf(toppingIds);
            this.drinkPrice = drinkPrice;
            this.toppingPrices = toppingPrices == null ? List.of() : new ArrayList<>(toppingPrices);
        }

        /**
         * Returns the drink id.
         *
         * @return drink id
         */
        public int getDrinkId() {
            return drinkId;
        }

        /**
         * Returns the ice level id.
         *
         * @return ice level id
         */
        public int getIceLevelId() {
            return iceLevelId;
        }

        /**
         * Returns the sweetness id.
         *
         * @return sweetness id
         */
        public int getSweetnessId() {
            return sweetnessId;
        }

        /**
         * Returns the topping ids.
         *
         * @return topping ids
         */
        public List<Integer> getToppingIds() {
            return toppingIds;
        }

        /**
         * Returns the drink price.
         *
         * @return drink price
         */
        public java.math.BigDecimal getDrinkPrice() {
            return drinkPrice;
        }

        /**
         * Returns the topping prices.
         *
         * @return topping prices
         */
        public List<java.math.BigDecimal> getToppingPrices() {
            return toppingPrices;
        }

        /**
         * Returns the sum of all topping prices.
         *
         * @return topping total
         */
        public java.math.BigDecimal getToppingTotal() {
            java.math.BigDecimal total = java.math.BigDecimal.ZERO;
            for (java.math.BigDecimal price : toppingPrices) {
                total = total.add(price);
            }
            return total;
        }
    }

    /**
     * Order count and sales total for a reporting period.
     */
    public static final class SalesSummary {
        /**
         * Order count.
         */
        private final int orderCount;
        /**
         * Sales total.
         */
        private final java.math.BigDecimal salesTotal;

        /**
         * Creates a sales summary record.
         *
         * @param orderCount order count
         * @param salesTotal sales total
         */
        public SalesSummary(int orderCount, java.math.BigDecimal salesTotal) {
            this.orderCount = orderCount;
            this.salesTotal = salesTotal;
        }

        /**
         * Returns the order count.
         *
         * @return order count
         */
        public int getOrderCount() {
            return orderCount;
        }

        /**
         * Returns the sales total.
         *
         * @return sales total
         */
        public java.math.BigDecimal getSalesTotal() {
            return salesTotal;
        }
    }

    /**
     * Order count, sales total, and tips for a store hour.
     */
    public static final class HourlySales {
        /**
         * Hour.
         */
        private final int hour;
        /**
         * Order count.
         */
        private final int orderCount;
        /**
         * Sales total.
         */
        private final java.math.BigDecimal salesTotal;
        /**
         * Tips total.
         */
        private final java.math.BigDecimal tipsTotal;

        /**
         * Creates an hourly sales record.
         *
         * @param hour hour
         * @param orderCount order count
         * @param salesTotal sales total
         * @param tipsTotal tips total
         */
        public HourlySales(
                int hour,
                int orderCount,
                java.math.BigDecimal salesTotal,
                java.math.BigDecimal tipsTotal) {
            this.hour = hour;
            this.orderCount = orderCount;
            this.salesTotal = salesTotal;
            this.tipsTotal = tipsTotal;
        }

        /**
         * Returns the hour.
         *
         * @return hour
         */
        public int getHour() {
            return hour;
        }

        /**
         * Returns the hour label, such as "11:00-12:00".
         *
         * @return hour label
         */
        public String getHourLabel() {
            return String.format(Locale.ROOT, "%02d:00-%02d:00", hour, (hour + 1) % 24);
        }

        /**
         * Returns the order count.
         *
         * @return order count
         */
        public int getOrderCount() {
            return orderCount;
        }

        /**
         * Returns the sales total.
         *
         * @return sales total
         */
        public java.math.BigDecimal getSalesTotal() {
            return salesTotal;
        }

        /**
         * Returns the tips total.
         *
         * @return tips total
         */
        public java.math.BigDecimal getTipsTotal() {
            return tipsTotal;
        }
    }

    /**
     * Inventory item and estimated units consumed by drink sales.
     */
    public static final class ProductUsage {
        /**
         * Item id.
         */
        private final int itemId;
        /**
         * Display name.
         */
        private final String name;
        /**
         * Units used.
         */
        private final int unitsUsed;

        /**
         * Creates a product usage record.
         *
         * @param itemId item id
         * @param name display name
         * @param unitsUsed units used
         */
        public ProductUsage(int itemId, String name, int unitsUsed) {
            this.itemId = itemId;
            this.name = name;
            this.unitsUsed = unitsUsed;
        }

        /**
         * Returns the item id.
         *
         * @return item id
         */
        public int getItemId() {
            return itemId;
        }

        /**
         * Returns the name.
         *
         * @return name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the units used.
         *
         * @return units used
         */
        public int getUnitsUsed() {
            return unitsUsed;
        }
    }

    /**
     * Sales totals and date bounds for a dataset week.
     */
    public static final class WeeklySales {
        /**
         * Dataset week number from 1 to 52.
         */
        private final int weekNumber;
        /**
         * Week start date, or null if no history is available.
         */
        private final LocalDate weekStart;
        /**
         * Week end date, or null if no history is available.
         */
        private final LocalDate weekEnd;
        /**
         * Order count.
         */
        private final int orderCount;
        /**
         * Sales total.
         */
        private final java.math.BigDecimal salesTotal;

        /**
         * Creates a weekly sales record.
         *
         * @param weekNumber dataset week number from 1 to 52
         * @param weekStart week start date, or null if no history is available
         * @param weekEnd week end date, or null if no history is available
         * @param orderCount order count
         * @param salesTotal sales total
         */
        public WeeklySales(
                int weekNumber,
                LocalDate weekStart,
                LocalDate weekEnd,
                int orderCount,
                java.math.BigDecimal salesTotal) {
            this.weekNumber = weekNumber;
            this.weekStart = weekStart;
            this.weekEnd = weekEnd;
            this.orderCount = orderCount;
            this.salesTotal = salesTotal;
        }

        /**
         * Returns the week number.
         *
         * @return week number
         */
        public int getWeekNumber() {
            return weekNumber;
        }

        /**
         * Returns the week start.
         *
         * @return week start, or null if no history is available
         */
        public LocalDate getWeekStart() {
            return weekStart;
        }

        /**
         * Returns the week end.
         *
         * @return week end, or null if no history is available
         */
        public LocalDate getWeekEnd() {
            return weekEnd;
        }

        /**
         * Returns the order count.
         *
         * @return order count
         */
        public int getOrderCount() {
            return orderCount;
        }

        /**
         * Returns the sales total.
         *
         * @return sales total
         */
        public java.math.BigDecimal getSalesTotal() {
            return salesTotal;
        }
    }

    /**
     * Inventory stock and quantity needed to reach the minimum.
     */
    public static final class RestockItem {
        /**
         * Display name.
         */
        private final String name;
        /**
         * Stock quantity.
         */
        private final int stock;
        /**
         * Minimum stock to keep on hand.
         */
        private final int minStock;
        /**
         * Amount needed to reach the minimum.
         */
        private final int amountNeeded;

        /**
         * Creates a restock item record.
         *
         * @param name display name
         * @param stock stock quantity
         * @param minStock minimum stock to keep on hand
         * @param amountNeeded amount needed to reach the minimum
         */
        public RestockItem(String name, int stock, int minStock, int amountNeeded) {
            this.name = name;
            this.stock = stock;
            this.minStock = minStock;
            this.amountNeeded = amountNeeded;
        }

        /**
         * Returns the name.
         *
         * @return name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the stock.
         *
         * @return stock
         */
        public int getStock() {
            return stock;
        }

        /**
         * Returns the minimum stock.
         *
         * @return minimum stock
         */
        public int getMinStock() {
            return minStock;
        }

        /**
         * Returns the amount needed.
         *
         * @return amount needed
         */
        public int getAmountNeeded() {
            return amountNeeded;
        }
    }

    /**
     * Date and sales total for a day with peak sales.
     */
    public static final class PeakSalesDay {
        /**
         * Report date.
         */
        private final LocalDate date;
        /**
         * Sales total.
         */
        private final java.math.BigDecimal salesTotal;

        /**
         * Creates a peak sales day record.
         *
         * @param date report date
         * @param salesTotal sales total
         */
        public PeakSalesDay(LocalDate date, java.math.BigDecimal salesTotal) {
            this.date = date;
            this.salesTotal = salesTotal;
        }

        /**
         * Returns the date.
         *
         * @return date
         */
        public LocalDate getDate() {
            return date;
        }

        /**
         * Returns the sales total.
         *
         * @return sales total
         */
        public java.math.BigDecimal getSalesTotal() {
            return salesTotal;
        }
    }

    /**
     * Drink name, order count, and sales total.
     */
    public static final class TopSellingDrink {
        /**
         * Display name.
         */
        private final String name;
        /**
         * Order count.
         */
        private final int orderCount;
        /**
         * Sales total.
         */
        private final java.math.BigDecimal salesTotal;

        /**
         * Creates a top selling drink record.
         *
         * @param name display name
         * @param orderCount order count
         * @param salesTotal sales total
         */
        public TopSellingDrink(String name, int orderCount, java.math.BigDecimal salesTotal) {
            this.name = name;
            this.orderCount = orderCount;
            this.salesTotal = salesTotal;
        }

        /**
         * Returns the name.
         *
         * @return name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the order count.
         *
         * @return order count
         */
        public int getOrderCount() {
            return orderCount;
        }

        /**
         * Returns the sales total.
         *
         * @return sales total
         */
        public java.math.BigDecimal getSalesTotal() {
            return salesTotal;
        }
    }

    /**
     * Order count and sales total for a date.
     */
    public static final class DailySales {
        /**
         * Report date.
         */
        private final LocalDate date;
        /**
         * Order count.
         */
        private final int orderCount;
        /**
         * Sales total.
         */
        private final java.math.BigDecimal salesTotal;

        /**
         * Creates a daily sales record.
         *
         * @param date report date
         * @param orderCount order count
         * @param salesTotal sales total
         */
        public DailySales(LocalDate date, int orderCount, java.math.BigDecimal salesTotal) {
            this.date = date;
            this.orderCount = orderCount;
            this.salesTotal = salesTotal;
        }

        /**
         * Returns the date.
         *
         * @return date
         */
        public LocalDate getDate() {
            return date;
        }

        /**
         * Returns the order count.
         *
         * @return order count
         */
        public int getOrderCount() {
            return orderCount;
        }

        /**
         * Returns the sales total.
         *
         * @return sales total
         */
        public java.math.BigDecimal getSalesTotal() {
            return salesTotal;
        }
    }

    /**
     * Sales history date range, totals, and menu item count.
     */
    public static final class SalesHistorySummary {
        /**
         * First sale date, or null if no history is available.
         */
        private final LocalDate firstDate;
        /**
         * Last sale date, or null if no history is available.
         */
        private final LocalDate lastDate;
        /**
         * Weeks of history.
         */
        private final int weeksOfHistory;
        /**
         * Total orders.
         */
        private final int totalOrders;
        /**
         * Total sales.
         */
        private final java.math.BigDecimal totalSales;
        /**
         * Total menu items.
         */
        private final int totalMenuItems;

        /**
         * Creates a sales history summary record.
         *
         * @param firstDate first sale date, or null if no history is available
         * @param lastDate last sale date, or null if no history is available
         * @param weeksOfHistory weeks of history
         * @param totalOrders total orders
         * @param totalSales total sales
         * @param totalMenuItems total menu items
         */
        public SalesHistorySummary(
                LocalDate firstDate,
                LocalDate lastDate,
                int weeksOfHistory,
                int totalOrders,
                java.math.BigDecimal totalSales,
                int totalMenuItems) {
            this.firstDate = firstDate;
            this.lastDate = lastDate;
            this.weeksOfHistory = weeksOfHistory;
            this.totalOrders = totalOrders;
            this.totalSales = totalSales;
            this.totalMenuItems = totalMenuItems;
        }

        /**
         * Returns the first date.
         *
         * @return first date, or null if no history is available
         */
        public LocalDate getFirstDate() {
            return firstDate;
        }

        /**
         * Returns the last date.
         *
         * @return last date, or null if no history is available
         */
        public LocalDate getLastDate() {
            return lastDate;
        }

        /**
         * Returns the weeks of history.
         *
         * @return weeks of history
         */
        public int getWeeksOfHistory() {
            return weeksOfHistory;
        }

        /**
         * Returns the total orders.
         *
         * @return total orders
         */
        public int getTotalOrders() {
            return totalOrders;
        }

        /**
         * Returns the total sales.
         *
         * @return total sales
         */
        public java.math.BigDecimal getTotalSales() {
            return totalSales;
        }

        /**
         * Returns the total menu items.
         *
         * @return total menu items
         */
        public int getTotalMenuItems() {
            return totalMenuItems;
        }
    }

    /**
     * Sweetness option id and percentage.
     */
    public static final class SweetnessOption {
        /**
         * Record id.
         */
        private final int id;
        /**
         * Sweetness percentage.
         */
        private final int percent;

        /**
         * Creates a sweetness option record.
         *
         * @param id record id
         * @param percent sweetness percentage
         */
        public SweetnessOption(int id, int percent) {
            this.id = id;
            this.percent = percent;
        }

        /**
         * Returns the id.
         *
         * @return id
         */
        public int getId() {
            return id;
        }

        /**
         * Returns the sweetness percentage.
         *
         * @return sweetness percentage
         */
        public int getPercent() {
            return percent;
        }
    }

    /**
     * Ice level option id and name.
     */
    public static final class IceLevelOption {
        /**
         * Record id.
         */
        private final int id;
        /**
         * Display name.
         */
        private final String name;

        /**
         * Creates an ice level option record.
         *
         * @param id record id
         * @param name display name
         */
        public IceLevelOption(int id, String name) {
            this.id = id;
            this.name = name;
        }

        /**
         * Returns the id.
         *
         * @return id
         */
        public int getId() {
            return id;
        }

        /**
         * Returns the name.
         *
         * @return name
         */
        public String getName() {
            return name;
        }
    }

    /**
     * Topping option id, name, and price.
     */
    public static final class ToppingOption {
        /**
         * Record id.
         */
        private final int id;
        /**
         * Display name.
         */
        private final String name;
        /**
         * Topping price.
         */
        private final java.math.BigDecimal price;

        /**
         * Creates a topping option record.
         *
         * @param id record id
         * @param name display name
         * @param price topping price
         */
        public ToppingOption(int id, String name, java.math.BigDecimal price) {
            this.id = id;
            this.name = name;
            this.price = price;
        }

        /**
         * Returns the id.
         *
         * @return id
         */
        public int getId() {
            return id;
        }

        /**
         * Returns the name.
         *
         * @return name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the price.
         *
         * @return price
         */
        public java.math.BigDecimal getPrice() {
            return price;
        }
    }
}
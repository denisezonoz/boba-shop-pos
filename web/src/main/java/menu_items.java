import java.math.BigDecimal;
import java.util.List;

/**
 * Immutable record of a menu drink's id, name, category, price, sold-out status,
 * and the names of its recipe's ingredients.
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public final class menu_items {
    /**
     * Record id.
     */
    private final int id;
    /**
     * Display name.
     */
    private final String name;
    /**
     * Drink category.
     */
    private final String category;
    /**
     * Drink price.
     */
    private final BigDecimal price;
    /**
     * Whether a manager has marked this drink unavailable.
     */
    private final boolean soldOut;
    /**
     * Inventory names of the drink's recipe ingredients, in item id order.
     */
    private final List<String> ingredients;
    /**
     * The drink's recipe ingredients (tea/coffee/matcha base, milk, etc.), comma-separated
     * and excluding packaging supplies; empty when the drink has no recipe on file.
     */
    private final String description;

    /**
     * Creates a menu item record.
     *
     * @param id drink id
     * @param name drink name
     * @param category drink category
     * @param price drink price
     * @param soldOut whether the drink is marked sold out
     */
    public menu_items(int id, String name, String category, BigDecimal price, boolean soldOut) {
        this(id, name, category, price, soldOut, List.of(), "");
    }

    /**
     * Creates a menu item record with its recipe ingredients and description (SCRUM-181).
     *
     * @param id drink id
     * @param name drink name
     * @param category drink category
     * @param price drink price
     * @param soldOut whether the drink is marked sold out
     * @param ingredients inventory names of the drink's recipe ingredients
     * @param description the drink's recipe ingredients, comma-separated
     */
    public menu_items(int id, String name, String category, BigDecimal price, boolean soldOut,
                       List<String> ingredients, String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.soldOut = soldOut;
        this.ingredients = List.copyOf(ingredients);
        this.description = description == null ? "" : description;
    }

    /**
     * Returns the drink id.
     *
     * @return drink id
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the drink name.
     *
     * @return drink name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the drink category.
     *
     * @return drink category
     */
    public String getCategory() {
        return category;
    }

    /**
     * Returns the drink price.
     *
     * @return drink price
     */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * Returns whether the drink is marked sold out.
     *
     * @return true if a manager has marked this drink unavailable
     */
    public boolean isSoldOut() {
        return soldOut;
    }

    /**
     * Returns the inventory names of the drink's recipe ingredients. The kiosk
     * uses them to draw each drink's visible toppings (pearls, jellies, ice cream, ...).
     *
     * @return ingredient names, in item id order
     */
    public List<String> getIngredients() {
        return ingredients;
    }

    /**
     * Returns the drink's recipe ingredients (tea/coffee/matcha base, milk, etc.), so
     * the Customer Kiosk can show what's actually in a drink before it's ordered (SCRUM-181).
     *
     * @return comma-separated ingredient names, excluding packaging supplies; empty if none on file
     */
    public String getDescription() {
        return description;
    }
}

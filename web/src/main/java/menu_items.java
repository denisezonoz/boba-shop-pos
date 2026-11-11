import java.math.BigDecimal;

/**
 * Immutable record of a menu drink's id, name, category, price, sold-out status,
 * and whether its recipe includes pearls.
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
     * Whether the drink's recipe includes tapioca pearls.
     */
    private final boolean hasPearls;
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
        this(id, name, category, price, soldOut, false, "");
    }

    /**
     * Creates a menu item record with its pearl flag.
     *
     * @param id drink id
     * @param name drink name
     * @param category drink category
     * @param price drink price
     * @param soldOut whether the drink is marked sold out
     * @param hasPearls whether the drink's recipe includes pearls
     */
    public menu_items(int id, String name, String category, BigDecimal price, boolean soldOut, boolean hasPearls) {
        this(id, name, category, price, soldOut, hasPearls, "");
    }

    /**
     * Creates a menu item record with its pearl flag and recipe description (SCRUM-181).
     *
     * @param id drink id
     * @param name drink name
     * @param category drink category
     * @param price drink price
     * @param soldOut whether the drink is marked sold out
     * @param hasPearls whether the drink's recipe includes pearls
     * @param description the drink's recipe ingredients, comma-separated
     */
    public menu_items(int id, String name, String category, BigDecimal price, boolean soldOut, boolean hasPearls,
                       String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.soldOut = soldOut;
        this.hasPearls = hasPearls;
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
     * Returns whether the drink's recipe includes pearls. Sent to the kiosk as
     * {@code hasPearls} so its drink drawing shows pearls only when they are in it.
     *
     * @return true if the recipe includes pearls
     */
    public boolean getHasPearls() {
        return hasPearls;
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

/**
 * Immutable record of an inventory items's id, name, and stock.
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public final class inventory_item {
    private final int id;
    private final String name;
    private final int stock;

    /**
     * Creates an inventory item record.
     * @param id  inventory item id
     * @param name inventory item name
     * @param stock inventory item stock
     */
    public inventory_item(int id, String name, int stock) {
        this.id = id;
        this.name = name;
        this.stock = stock;
    }

    /**
     * Returns the inventory item id.
     *
     * @return inventory item id
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the inventory item name.
     *
     * @return inventory item name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the inventory item stock.
     *
     * @return inventory item stock
     */
    public int getStock() {
        return stock;
    }
}

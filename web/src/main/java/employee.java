/**
 * Immutable record of an employee's id, name, and position.
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public final class employee {
    private final int id;
    private final String name;
    private final String position;

    /**
     * Creates an employee record.
     *
     * @param id employee id
     * @param name employee name
     * @param position employee position
     */
    public employee(int id, String name, String position) {
        this.id = id;
        this.name = name;
        this.position = position;
    }

    /**
     * Returns the employee id.
     *
     * @return employee id
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the employee name.
     *
     * @return employee name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the employee position.
     *
     * @return employee position
     */
    public String getPosition() {
        return position;
    }
}

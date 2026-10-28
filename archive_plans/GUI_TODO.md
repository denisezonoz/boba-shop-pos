# GUI_TODO.md

Audit of `gui_cashier_manager` against the 5 required demo features, plus the
database-update evidence requirement — and the task assigned to each
teammate to close the gap. Each task section below is self-contained: jump
straight to your name and you'll find the guide, acceptance criteria, and
reviewers in one place.

**Architecture note:** `database.java` currently has zero INSERT/UPDATE/DELETE
statements — only four `SELECT` methods (`getMenuItems`, `getSweetnessOptions`,
`getIceLevels`, `getToppings`). This explains most of the gaps below: nothing
in the app writes to the database yet, so "evidence of DB updating" cannot
currently be demoed at all.

**Cross-task dependency:** Task 1 (cashier checkout) needs an employee to
attach to each sale, and Task 4 (employees) is what builds `getEmployees()`.
Will and Denise should sync on the shape of that method so Task 1 can reuse
it directly instead of duplicating it.

---

## Jump to your task

| # | Feature | Assignee | Reviewers | Status |
|---|---|---|---|---|
| [1](#task-1--cashier-submit-orders) | Cashier: submit orders | **Will Wittman** | Elisa Bibb, Alan Conde | In progress |
| [2](#task-2--manager-viewaddupdate-menu-items--prices) | Manager: menu items & prices | **Andy Chen** | Elisa Bibb, Denise Zonoz | Partially started |
| [3](#task-3--manager-viewaddupdate-inventory-items--quantities) | Manager: inventory items & quantities | **Elisa Bibb** | Andy Chen, Denise Zonoz | Not started |
| [4](#task-4--manager-viewaddupdatemanage-employees) | Manager: employees | **Denise Zonoz** | Elisa Bibb, Will Wittman | Not started |
| [5](#task-5--manager-viewcreate-day-to-day-reports) | Manager: reports | **Alan Conde** | Elisa Bibb, Will Wittman | Implemented; runtime DB verification pending |

---

# TASK 1 — Cashier: submit orders
### Assignee: Will Wittman · Reviewers: Elisa Bibb, Alan Conde · Status: In progress

### Current state
**Done:**
- Full cashier UI — category sidebar, searchable product grid (live from
  `drink` table), customization screen (sweetness/ice/toppings, all live from
  DB), running order panel with subtotal, checkout button.

**Done:**
- Checkout accepts exactly one drink and saves one row to `sales_history`.
  Multiple drinks or multiple toppings are rejected, and the order remains
  in the GUI if saving fails.
- A cashier must be selected from the `employees` table before checkout.
- Topping selection is limited to one topping to match the existing
  `sales_history.topping_id` column.

**Still not done:**
- No inventory decrement on sale (not required for checkout persistence, but
  worth noting since `drink_ingredient` exists for exactly this).

### Acceptance criteria
- [x] Selecting an employee, building a one-drink order, and checking out
      inserts one row into `sales_history` with the correct `drink_id`,
      `ice_level_id`, `sweetness_id`, `topping_id`, `drink_price`,
      `topping_price`.
- [x] Checkout rejects orders with multiple drinks or multiple toppings.
- [ ] Querying `sales_history` in psql immediately after checkout shows the
      new rows.
- [x] Checking out with no employee selected shows a clear validation
      message, not a crash or raw `SQLException`.
- [x] Existing cashier flows (search, customize, add to order, remove)
      still work unchanged.

---

# TASK 2 — Manager: view/add/update menu items & prices
### Assignee: Andy Chen · Reviewers: Elisa Bibb, Denise Zonoz · Status: Partially started

### Current state
**Done:**
- Read-only `TableView` of the `drink` table (id, name, category, price) in
  `showManagerView()`.

**Not started:**
- No "Add item," "Edit," or "Delete" controls in the GUI.
- No `insertDrink`/`updateDrink`/`deleteDrink` methods in `database.java`.

This is the feature closest to being demo-ready for the "evidence"
requirement (single table, simple schema) — **prioritize this one**.

### What needs to be done
1. Add `insertDrink(name, category, price)` and `updateDrink(id, name,
   category, price)` to `database.java`, writing to the `drink` table.
2. Add an "Add item" button + form (name, category, price) to the
   Manager/Menu view.
3. Make the existing `TableView` editable, or add an "Edit" button per row,
   so an existing drink's name/category/price can be changed.
4. Refresh the table from the DB after every add/update so the GUI
   reflects the change without restarting the app.
5. Validate price is a positive number and name is non-empty before
   submitting.

### Acceptance criteria
- [ ] Adding a new drink via the GUI creates a new row in `drink` (verified
      in psql) and appears in the table immediately.
- [ ] Editing an existing drink's name/category/price updates the
      corresponding row in `drink` and the table refreshes to show the new
      value.
- [ ] Invalid input (empty name, non-numeric or negative price) is
      rejected with a user-facing message — no exception dialog or crash.
- [ ] This is the primary "evidence of DB update reflecting in GUI" demo —
      test it end-to-end multiple times to confirm it's reliably
      repeatable live.

---

# TASK 3 — Manager: view/add/update inventory items & quantities
### Assignee: Elisa Bibb · Reviewers: Andy Chen, Denise Zonoz · Status: Not started

### Current state
- No inventory screen, tab, or button anywhere in the GUI.
- No inventory-related methods in `database.java` (the only inventory logic
  that exists is in standalone `.sql` files — `menu_item_inventory.sql`,
  `high_stock_items.sql` — run manually via psql, not called from Java).

### What needs to be done
1. Add `getInventory()`, `insertInventoryItem(name, stock)`, and
   `updateInventoryStock(id, newStock)` to `database.java` against the
   `inventory` table.
2. Add a new "Inventory" tab/section to the Manager view with a
   `TableView` (item_id, name, stock).
3. Add an "Add item" form and edit support (inline or button) for updating
   an existing item's stock quantity.
4. Validate stock >= 0 client-side (matches the table's `CHECK`
   constraint) so a constraint violation never surfaces as a raw SQL
   error.

### Acceptance criteria
- [ ] Manager can view all inventory items and current stock counts.
- [ ] Adding a new inventory item inserts a row into `inventory`, visible
      in the GUI immediately and verifiable via psql.
- [ ] Updating an existing item's stock updates the row in `inventory` and
      the GUI reflects the new value.
- [ ] Negative stock input is rejected client-side with a clear message.

---

# TASK 4 — Manager: view/add/update/manage employees
### Assignee: Denise Zonoz · Reviewers: Elisa Bibb, Will Wittman · Status: Not started

### Current state
- No employee screen in the GUI.
- No employee CRUD methods in `database.java` (`staff_list.sql` is a
  standalone query only).
- Ties back to Task 1's missing employee/session concept — building this
  screen first could double as the place a cashier "logs in" before
  building an order.

### What needs to be done
1. Add `getEmployees()`, `insertEmployee(name, position)`, and
   `updateEmployee(id, name, position)` to `database.java` against the
   `employees` table.
2. Add a new "Employees" tab/section to the Manager view with a
   `TableView` (employee_id, name, position).
3. Add an "Add employee" form (name, position — Cashier/Barista/Manager)
   and edit support for existing employees.
4. **Sync with Will Wittman (Task 1):** the cashier checkout screen needs
   an employee picker, so `getEmployees()` should be reusable there as-is.

### Acceptance criteria
- [ ] Manager can view the full employee list.
- [ ] Adding a new employee inserts a row into `employees`, visible in the
      GUI and in psql.
- [ ] Updating an employee's name/position updates the corresponding row
      and the GUI reflects it.
- [ ] `getEmployees()` is confirmed working when called from the cashier
      view in Task 1 (no duplicate method needed).

---

# TASK 5 — Manager: view/create day-to-day reports
### Assignee: Alan Conde · Reviewers: Elisa Bibb, Will Wittman · Status: Implemented; runtime DB verification pending

### Previous state (before report implementation)
- The manager view shows menu data with "no actual analytics" (per the
  latest commit message), confirmed in code: `showManagerView()` has no
  charts, aggregates, or report tables.
- Decent raw material already exists as standalone SQL: `peak_sales_day.sql`,
  `weekly_sales_history.sql`, `sales_within_past_hour.sql`,
  `evidence_summary.sql`, `value_drinks_under_6.sql`, etc. — none of these
  are called from Java.

### Implementation delivered
1. Port 2–3 of the existing standalone SQL analytics queries into
   `database.java` methods returning simple result objects — base these on
   `weekly_sales_history.sql`, `peak_sales_day.sql`, and
   `evidence_summary.sql` already in `sql_queries/`. Suggested methods:
   `getWeeklySales()`, `getPeakSalesDay()`, `getTotalSalesSummary()`.
2. Add a "Reports" tab/section to the Manager view presenting these as
   tables/labels — charts are not required to satisfy "view reports."
3. Pick reports that are genuinely day-to-day useful: e.g. today's/this
   week's total sales, peak sales day, current top-selling drinks.

### Acceptance criteria
- [ ] Manager can open a Reports section and see at least 2 distinct
      reports pulling live data from the database (not hardcoded values).
- [x] Reports include KPI cards, an eight-week sales chart, and a top-selling
      drinks table, all populated by live JDBC queries.
- [x] Reports include a daily-sales trend plot at the bottom of the page.
- [ ] Each report's numbers match what the equivalent standalone SQL query
      returns when run directly in psql.
- [ ] Reports reflect new data after a write lands elsewhere — e.g. after
      Task 1's checkout write, a sales total report shows the new total on
      refresh.

---

## Summary table

| Feature | GUI | DB reads | DB writes |
|---|---|---|---|
| 1. Cashier orders | Done | Done | Done (checkout inserts sales history rows) |
| 2. Menu items/prices | View only | Done | Missing |
| 3. Inventory | Missing | Missing | Missing |
| 4. Employees | Missing | Missing | Missing |
| 5. Reports | Implemented | Live report queries | n/a |

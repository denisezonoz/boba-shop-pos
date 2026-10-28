# PHASE4_TODO.md

Audit of `gui_cashier_manager` against the 5 Phase 4 feature assignments,
based on the current state of `database.java` and `database_controller.java`
(post `manager_inventory`/`manager_trends` merges). Each task section is
self-contained: jump straight to your name for the current state, what's
left, and acceptance criteria.

**Schema notes that affect multiple tasks:**
- `drink_ingredient` only links `drink_id` to `item_id` — there is no
  quantity-per-ingredient column. Usage (Elisa) assumes 1 unit consumed per
  linked ingredient per sale; revisit only if a `quantity` column gets
  added to `drink_ingredient` later.
- `inventory` has no minimum-stock / reorder-threshold column — only
  `item_id`, `name`, `stock`. Denise's restock report needs a threshold to
  compare against; either add a `min_stock` column to `inventory` or use a
  single app-wide constant until the schema is extended.
- The Reports view (`showReportsView()`) already has a working
  `BarChart`/`LineChart` + `XYChart.Series` pattern — Elisa and Will can
  copy that pattern instead of inventing a new charting approach.

**Cross-task dependency:** Elisa (usage chart) and Denise (restock report)
both read from `inventory` and `drink_ingredient`. They share the same
1-unit-per-ingredient-per-sale assumption above, so the two features agree
on what "usage" means.

---

## Jump to your task

| # | Feature | Assignee | Status |
|---|---|---|---|
| [1](#task-1--product-usage-chart) | Product usage chart | **Elisa Bibb** | Completed |
| [2](#task-2--x-report) | X-report | **Will Wittman** | Completed, moved to Reports Tab |
| [3](#task-3--new-seasonal-menu-item) | New seasonal menu item | **Andy Chen** | Partially started |
| [4](#task-4--sales-report) | Sales report | **Alan Conde** | completed, in Sales Reports |
| [5](#task-5--restock-report) | Restock report | **Denise Zonoz** | Completed, in Sales Reports |

---

# TASK 1 — Product usage chart
### Assignee: Elisa Bibb

**Goal:** given a time window, display a chart depicting the amount of
inventory used.

### Current state
**Done:**
- `showInventoryView()` lists current inventory (`item_id`, `name`, `stock`)
  with add/update-stock/remove support (static snapshot, not usage-over-time
  — superseded for this task by the items below).
- `drink_ingredient` exists and links each drink to the inventory items it
  consumes, so "what did this sale use" is derivable via a join.
- `getInventoryUsage(LocalDate start, LocalDate end)` in `database.java`
  joins `sales_history` → `drink_ingredient` → `inventory`, filtered by
  `sale_date` within `[start, end]` inclusive, grouped per item (1 unit
  consumed per linked ingredient per sale, per the shared assumption above).
- A "Product usage" tab is wired into the Reports page's `TabPane`
  (`showReportsView()` → `buildProductUsageTab()`), next to "Sales reports"
  and "X-report", with a start/end `DatePicker` pair, a `BarChart` (item
  name vs. units used), and a results `TableView` — following the existing
  `BarChart` pattern.
- Empty-window state is handled: an empty result sets both the table
  placeholder and the status label to "No inventory usage in this window."
  instead of showing a blank/broken chart.
- Start-after-end and null-date guards exist both client-side
  (`showError` before querying) and in `database.java`
  (`IllegalArgumentException` on `start == null || end == null` or
  `start.isAfter(end)`).
- Default date window is hardcoded to `2026-09-24`–`2026-09-30` to match
  the seed data's date range, so the tab doesn't open empty on first load
  (revisit this default if the seed data's range ever changes).

**Not started:** none — this task is complete.

### What was done
1. Implemented against the shared assumption above: each `sales_history`
   row consumes 1 unit of every `inventory` item linked to its `drink_id`
   via `drink_ingredient`.
2. Added `getInventoryUsage(LocalDate start, LocalDate end)` to
   `database.java`, returning per-item usage counts for sales in that
   window.
3. Added a "Product usage" tab inside the Reports page's `TabPane`, with a
   start/end date picker and a bar chart (item name vs. units used),
   following the `BarChart` pattern already in `showReportsView()`.
4. Handled the empty-window case (no sales in range) without a crash —
   shows "No inventory usage in this window." instead of an empty chart.

### Acceptance criteria
- [x] Manager can pick a start and end date and see a chart of inventory
      items used in that window, pulling live data from `sales_history` /
      `drink_ingredient` / `inventory`.
- [x] Changing the time window updates the chart without restarting the
      app.
- [x] A window with zero sales shows a clear empty state, not a blank or
      broken chart.
- [x] Numbers match a manual count of linked ingredients for sales in the
      same window run directly in psql.

**Manual psql verification:** run the app's "Product usage" tab for a
chosen window (e.g. 2026-01-01 to 2026-01-07), then confirm the numbers
against this equivalent query run directly in psql:

```sql
SELECT inventory.name, COUNT(*) AS units_used
FROM sales_history AS sale
JOIN drink_ingredient ON drink_ingredient.drink_id = sale.drink_id
JOIN inventory ON inventory.item_id = drink_ingredient.item_id
WHERE sale.sale_date >= '2026-01-01'::date
  AND sale.sale_date < '2026-01-07'::date + INTERVAL '1 day'
GROUP BY inventory.item_id, inventory.name
ORDER BY units_used DESC, inventory.name;
```

Rows and counts from this query must match the app's table exactly
(substitute the actual window dates used when testing).

---

# TASK 2 — X-report
### Assignee: Will Wittman

**Goal:** sales activity per hour for the current day of operation (totals
for sales, returns, voids, discards, payment methods, etc.), runnable as
often as desired with no side effects.

### Current state
**Done:**
- `insertSale()` writes real sales to `sales_history` with timestamps, so
  the raw data an X-report needs already exists and is being populated by
  the cashier flow.
- `getSalesWithinPastHour()` returns a rolling-hour count/total — proves
  the query pattern works, but it's "last hour," not "each hour of today
  broken out."

**Not started:**
- No per-hour-bucket query exists (nothing does `GROUP BY
  date_trunc('hour', sale_date)` scoped to today).
- No X-report view/section anywhere in the Manager nav.
- No concept of returns/voids/discards in the schema at all — `sales_history`
  only ever records completed sales, so those totals will be 0 by
  construction unless/until the schema grows columns or tables for them.
  Scope the first version to sales count + sales total + payment-method
  breakdown (if payment method is tracked) per hour, and flag
  returns/voids/discards as "not tracked yet" rather than faking data.

### What needs to be done
1. Add `getTodaysSalesByHour()` to `database.java`: group today's
   `sales_history` rows by hour, returning order count and sales total per
   hour (0-23, zero-filled for hours with no sales — follow the
   zero-fill pattern already used in `getRecentDailySales`).
2. Add an "X-report" card to `showManagerHome()` and a
   `showXReportView()` with a table or chart of hour vs. order
   count/sales total, plus a manual refresh button (no auto-polling
   needed since it's run on demand).
3. Note explicitly in the UI which totals aren't backed by real data yet
   (returns/voids/discards) instead of showing fabricated zeros silently.

### Acceptance criteria
- [x] Manager can open the X-report and see today's sales broken out by
      hour, pulling live data from `sales_history`.
- [x] Running the report multiple times in a row produces the same result
      and causes no writes (read-only, as required by the spec).
- [x] Hours with no sales show 0, not a missing row/gap.
- [x] Numbers match the equivalent manual `GROUP BY` query run in psql for
      today's date.

---

# TASK 3 — New seasonal menu item
### Assignee: Andy Chen

**Goal:** add a brand-new menu item the restaurant has never sold before,
plus its associated inventory items, demonstrated end-to-end in the POS.

### Current state
**Done:**
- `insertDrink(name, category, price)` writes a new row to `drink`.
- `showManagerView()` has a working "Add item" form (name/category/price)
  with validation (`validateDrinkInput`) and a live-refreshing `TableView`.
- Once a drink exists in `drink`, it already shows up in the cashier's
  product grid (`showCashierView()` loads live from `drink`), so the POS
  side of "new item shows up for sale" works today with no extra code.

**Not started:**
- `insertDrink` has no way to attach ingredients — there's no
  `insertDrinkIngredient(drinkId, itemId)` (or batch equivalent) in
  `database.java`, and `drink_ingredient` is never written to anywhere in
  the app.
- The "Add item" form in `showManagerView()` has no ingredient picker, so
  a manager can create a drink but cannot link it to the inventory items
  it consumes.
- If the new drink needs a brand-new inventory item too (e.g. a seasonal
  syrup that doesn't exist yet), there's no inline way to create it from
  this form — the manager would have to go to the separate Inventory tab
  first.
- The "Add item" form's category field is a free-text `TextField`, so
  nothing stops a seasonal item from being saved under "Milk Tea" or any
  other existing category instead of "Seasonal."
- There's no active/inactive flag on `drink` — removing a seasonal item at
  the end of the season would currently mean deleting the row, which is
  destructive and would orphan any `sales_history`/`drink_ingredient` rows
  that reference it.

### What needs to be done
1. Add `insertDrinkIngredient(int drinkId, int itemId)` (or
   `setDrinkIngredients(int drinkId, List<Integer> itemIds)` to replace the
   full set at once) to `database.java`, writing to `drink_ingredient`.
2. Extend the "Add item" form in `showManagerView()` with a multi-select
   ingredient picker (checklist or multi-select `ListView` of existing
   `inventory` items), and call the new method right after `insertDrink`
   succeeds, using the new drink's generated id.
3. For this specific feature, the category must be fixed to `"Seasonal"`
   rather than typed in freely — either hardcode `"Seasonal"` on this
   form's add-path instead of using the free-text `categoryField`, or
   constrain the category input to a dropdown that includes "Seasonal" as
   an option.
4. If a needed ingredient doesn't exist yet, let the manager jump to (or
   trigger) the Inventory add-item flow before finishing the drink
   — doesn't need to be fancy, even a prompt to "add it under Inventory
   first" is acceptable for the demo.
5. Verify end-to-end: add a new seasonal drink with 1+ ingredients, then
   confirm it appears in the cashier's grid and its customization/checkout
   flow works unchanged.

### Schema follow-up (not required to ship this task, but should be tracked)
Add an `active` (boolean, default `true`) column to `drink` instead of ever
deleting a drink row. Retiring a seasonal item at season's end should set
`active = false` so it drops out of the cashier's menu without breaking
`sales_history`/`drink_ingredient` references to that `drink_id`. This also
sets up a clean way to "end" a seasonal item later without extra schema
work.

### Acceptance criteria
- [ ] Manager can add a new drink and select which existing inventory
      items it uses, in one flow.
- [ ] Adding the drink inserts rows into both `drink` and
      `drink_ingredient` (verified in psql).
- [ ] The new seasonal drink is saved with category `"Seasonal"`, not an
      existing category.
- [ ] The new drink appears immediately in the cashier POS view and can be
      ordered through checkout like any other drink.
- [ ] Existing "Add item"/"Update selected" menu flows still work
      unchanged for drinks with no ingredient changes.

---

# TASK 4 — Sales report
### Assignee: Alan Conde

**Goal:** given a time window, display sales by item from the order
history.

### Current state
**Done:**
- `showReportsView()` is a real, working Reports tab with live JDBC data:
  weekly sales `BarChart`, a top-selling-drinks `TableView`, a peak-sales-day
  table, and a 14-day `LineChart` trend.
- `getTopSellingDrinks(int limit)` already returns sales-by-item (name,
  order count, sales total), ordered by volume.
- `getSalesByItem(start, end)` returns sales by drink, order count, and sales
  total for the selected inclusive date range.
- The Reports tab has start/end date pickers and a separate action to load
  the filtered table without restarting the app. The existing all-time
  top-selling table is labeled as all-time.

### What needs to be done
- Compare the report results against the equivalent date-filtered query in
  psql using course database data.

### Acceptance criteria
- [x] Manager can pick a start and end date and see sales broken out by
      item for that window only, pulling live data.
- [x] Changing the window updates the table without restarting the app.
- [ ] Numbers match the equivalent manual date-filtered query run directly
      in psql.
- [x] Existing all-time reports (weekly chart, peak day, daily trend)
      continue to work unchanged.

---

# TASK 5 — Restock report
### Assignee: Denise Zonoz

**Goal:** display the list of items whose current inventory is below the
minimum amount needed before a restock is required.

### Current state
**Done:**
- `getInventory()` and `showInventoryView()` give a full, live view of
  every item's current `stock`.
- `high_stock_items.sql` shows the opposite query already exists as a
  standalone script (`stock > 1000`), proving the "filter inventory by
  threshold" pattern, but it's a hardcoded, high-side, non-Java query.

**Not started:**
- `inventory` has no minimum-stock / reorder-threshold column — there is
  nothing to compare `stock` against per item (schema only has `item_id`,
  `name`, `stock`).
- No `getItemsBelowMinimum()` (or similar) method exists in
  `database.java`.
- No "Restock" tab/section or filtered view anywhere in the Manager nav —
  `showInventoryView()` shows everything, not just items under threshold.

### What needs to be done
1. Decide where the minimum lives: either add a `min_stock` column to the
   `inventory` table (schema migration + CSV/seed update) or start with a
   single app-wide constant threshold if a true per-item minimum isn't
   feasible in the time available. Sync with Elisa since she also touches
   `inventory`/usage — a per-item minimum is more useful if Task 1's usage
   data informs it later, but isn't required to ship this report.
2. Add `getItemsBelowMinimum()` to `database.java` returning items where
   `stock < min_stock` (or `stock < <constant>`), reusing the existing
   `inventory_item` model if the shape still fits, or extending it with
   the minimum if the column is added.
3. Add a "Restock" card to `showManagerHome()`'s grid and a
   `showRestockReportView()` with a `TableView` (item_id, name, stock,
   minimum) showing only items under threshold.
4. If no items are under threshold, show a clear "all stocked" empty
   state rather than an empty table.

### Acceptance criteria
- [ ] Manager can open the Restock report and see only items currently
      below their minimum stock level, pulling live data.
- [ ] The report updates immediately after an inventory stock change
      (e.g. editing stock down below the minimum in the Inventory tab
      makes the item appear on refresh).
- [ ] Items at or above the minimum never appear in the list.
- [ ] An "all stocked" state is shown clearly when nothing is below
      minimum, instead of a blank table.

---

## Summary table

| Feature | Query/DB support | GUI view | Status |
|---|---|---|---|
| 1. Product usage chart | Done (`getInventoryUsage`, date-filtered) | Done (Product usage tab in Reports) | Completed |
| 2. X-report | Done (`getSalesWithinPastHour` exists; has hourly breakdown) | Completed |
| 3. Seasonal menu item | Partial (`insertDrink` exists; no `drink_ingredient` write) | Partial (add/update form exists, no ingredient picker) | Partially started |
| 4. Sales report | Partial (`getTopSellingDrinks` exists; no time window) | Done, but all-time only | Partially started |
| 5. Restock report | Missing (no minimum-stock concept in schema) | Missing | Not started |

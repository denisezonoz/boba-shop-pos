# Sprint 2 — Task TODO (Part 1)

Due: Nov 16, 2026

> **How to use this doc:** All new scrum features and subtasks go into a person's **Backlog** first. Once a task is finished, move it — don't copy it — out of Backlog and into the **Done by Meeting #** section for whichever meeting it was done by, so each task only appears in one place at a time. Add acceptance criteria as necessary. This document exists to track work completed over time — timelines, a description of the work done, and acceptance criteria for each item.

## Story Point Totals

| Person | Story Points |
| --- | --- |
| Elisa | 30 |
| Denise | 25 |
| Will | 25 |
| Andy | 24 |
| Alan | 20 |
| **Total** | **124** |

---

## ELISA

### Backlog

**SCRUM-17 — Kitchen Display**

- **SCRUM-97 — Test Kitchen Display**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-24, SCRUM-25, SCRUM-26, SCRUM-94, SCRUM-95, SCRUM-96
  - Story points: 2
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Verified a submitted order from both the Cashier Display and Customer Kiosk shows up on the Kitchen Display without a manual refresh
    - Verified marking an order complete removes/separates it correctly, and that recipe details and the aging/timer indicator render correctly
    - Checked on touch input (familiar end user, touch-first screen) and at pseudo-private/behind-the-counter screen width
    - Any bugs found are filed as GitHub issues

**SCRUM-114 — PR Reviews**

- **SCRUM-117 — Weather API PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-100, SCRUM-101, SCRUM-102, SCRUM-103, SCRUM-104, SCRUM-105
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the Weather Forecast subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-119 — Written Materials**

- **SCRUM-126 — Burndown Charts**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Sprint burndown chart (ideal + actual, remaining story points, at least 5 data points) generated and pasted in
    - Product burndown chart (ideal + actual) generated and pasted in
  - Note: held for Meeting 4 (the sprint's written-materials meeting) rather than assigned for Meeting 2 — needs the fullest possible data series, so it's pasted in at the very end alongside the rest of the written materials. Reassigned from Andy to Elisa on 2026-11-10.

### Done by Meeting 1

**SCRUM-31 — Customer Kiosk**

- **SCRUM-130 — Make Base Customer Kiosk Screen**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - `kiosk.html` scaffolded with a working `kiosk.js` (currently a "Coming soon" stub with no JS)
    - Fetches and renders the menu from the existing `GET /api/menu` endpoint, the same `api()` fetch pattern `cashier.js` uses
    - Page loads and is reachable without login (kiosk is a public page, not in `PROTECTED_PAGES`)

**SCRUM-114 — PR Reviews**

- **SCRUM-115 — Manager Dashboard PR Review**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-99, SCRUM-112, SCRUM-113
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - PR reviewed against the Manager Dashboard carryover subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged
  - Note: reassigned from Will to Elisa — Will didn't do this, Elisa did, by Meeting 1.

**SCRUM-119 — Written Materials**

- **SCRUM-120 — Meeting 1 Materials**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Meeting 1's agenda, minutes, and task assignment table are written up in `sprint2_materials_template.md`

- **SCRUM-134 — Sprint2 TODO in Repo**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - `sprint2_scrum_TODO.md` created and populated with the per-person task breakdown
    - `sprint2_materials_template.md` created and populated as the sprint's written-materials scaffold

### Done by Meeting 2

**SCRUM-31 — Customer Kiosk**

- **SCRUM-36 — Order Attribution for Kiosk (no employeeId)**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - `POST /api/orders` already exists and works (`Server.java` / `database.insertOrder`) — reused as-is, not rebuilt
    - It currently requires an `employeeId` (set by the Cashier's logged-in session); a kiosk order has no signed-in employee, so make `employeeId` optional or add a "kiosk" pseudo-employee so self-serve orders can still be submitted
    - Existing Cashier order submission is unaffected by this change
  - Note: implemented by making `employeeId` optional end-to-end — `Server.OrderRequest.employeeId` and `database.insertOrder` now take a nullable `Integer`, `sales_history.employee_id`'s `NOT NULL` constraint was dropped (migration: `sql_scripts/add_kiosk_orders.sql`), and the cashier/existence validation skips the employee check only when `employeeId` is null. Cashier's checkout flow still always sends a real employee id, so it's unaffected.

- **SCRUM-34 — Menu screen: category tabs**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-130 (base kiosk screen) ✅ done
  - Story points: 3
  - Est. time / Actual time: 2h / 2h
  - Acceptance criteria:
    - The full menu (all items, not an abbreviated subset) is browsable by category via tabs/filters, fetched from the existing `GET /api/menu`
    - Works with touch input on a publicly-viewable lobby kiosk screen; also usable via keyboard-and-mouse (accessibility)
    - Simple/self-explanatory enough for a casual, non-staff customer with no training
  - Note: reassigned from Denise to Elisa on 2026-11-04 — it's a hard dependency blocking Elisa's own SCRUM-38/92, Denise's SCRUM-37, and Andy's SCRUM-105, so Elisa is picking it up directly rather than waiting on Denise (who is traveling and only has bandwidth for SCRUM-113 before Meeting 2). SCRUM-38 (equal story points) moved to Denise in exchange to keep point totals even.

- **SCRUM-35 — Cart: add, remove, and edit items**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-34 (menu screen must exist to add items from)
  - Story points: 5
  - Est. time / Actual time: 2.5h / 2.5h
  - Acceptance criteria:
    - Customer can add a menu item to the cart from the menu screen
    - Customer can remove an item or change its quantity from the cart
    - Cart total updates immediately after any add/remove/edit

**SCRUM-119 — Written Materials**

- **SCRUM-121 — Meeting 2 Materials**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-120 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Meeting 2's agenda, minutes, and task assignment table are written up in `sprint2_materials_template.md`

### Done by Meeting 3

**SCRUM-17 — Kitchen Display**

- **SCRUM-182 — Change Order Number Generation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Order numbers shown to customers and on Kitchen Display tickets start at 1 for the first order of the business day and increment by 1 from there, instead of the current long, hard-to-remember number
    - Numbers reset at the start of each business day
    - No gaps or collisions across concurrent Cashier and Kiosk order submissions
  - Note: `orders.order_id` stays the real, never-reused primary/join key — it's still what `/api/kitchen/orders/{id}/complete` and `sales_history.order_id` use internally. A new `orders.daily_number` column (migration: `sql_scripts/add_daily_order_number.sql`) is the short number actually shown; it's computed atomically per order inside the existing checkout transaction via an upsert on a new `daily_order_counter(business_date, next_number)` table (`INSERT ... ON CONFLICT (business_date) DO UPDATE SET next_number = next_number + 1 RETURNING next_number`), so concurrent Cashier and Kiosk checkouts can't collide and a new date starts back at 1 on its own — no separate reset job needed. `database.insertOrder` now returns a `CreatedOrder(orderId, dailyNumber)`; `POST /api/orders` returns both as `orderId` and `orderNumber`. Kitchen Display, Kiosk confirmation, and Cashier checkout summary all show `dailyNumber` (falling back to `orderId` for historical orders placed before this existed) so the number told to a customer matches the ticket.

**SCRUM-31 — Customer Kiosk**

- **SCRUM-92 — Sold-Out Feature**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-34 ✅ done
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - A menu item marked sold out on the Manager Display is shown as unavailable on the kiosk menu
    - Sold-out items can't be added to the cart
  - Note: added an explicit `drink.sold_out` column (manual manager toggle, independent of inventory stock — stock is only ever consulted at checkout, not for menu visibility). Manager Dashboard's menu table gained a Status column and a "Mark sold out"/"Mark available" toggle button (`PATCH /api/menu/{id}/sold-out`). Kiosk's `renderMenu()` disables and badges sold-out items, and `addToCart()` guards against them as defense in depth. Cashier is intentionally unaffected — out of this ticket's scope.

- **SCRUM-181 — Add Drink Description to Ordering Card**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-38 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Each ordering card on the Customer Kiosk lists what's actually in the drink — tea/coffee/matcha base, milk type, and toppings — not just the drink name
    - Description stays legible at a glance
  - Note: this is a Customer Kiosk feature, not Kitchen Display — first implemented against the wrong screen and reverted, then redone here. `menu_items`/`GET /api/menu` gained a `description` field (a scalar subquery over `drink_ingredient`/`inventory`, excluding packaging supplies — no join fan-out, unlike the existing `hasPearls` flag's own EXISTS subquery this sits beside). The customization sheet (SCRUM-38), the kiosk's actual "ordering card," shows it under the drink name; toppings were already shown there via the existing sweetness/ice/topping chips.

- **SCRUM-137 — Tax Calculation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-37 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Checkout screen calculates and displays tax on the order subtotal
    - Submitted order total (sent to `POST /api/orders`) reflects tax, not just the item subtotal
  - Note: tax is computed server-side (`Server.TAX_RATE`, 8.25% — Texas state + College Station local) from the server-trusted drink/topping prices, never from client input, for kiosk orders only (cashier out of scope, same as tipping). Stored in a new `sales_history.tax_amount` column (migration: `sql_scripts/add_order_tax.sql`), on the order's first row only, same pattern as `tip_amount`. `POST /api/orders` returns the authoritative `taxAmount` so the confirmation screen matches what was recorded; the checkout screen shows a client-side estimate (same rate) before submission.

**SCRUM-119 — Written Materials**

- **SCRUM-122 — Meeting 3 Materials**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-121 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Meeting 3's agenda, minutes, and task assignment table are written up in `sprint2_materials_template.md`

### Done by Meeting 4

_None yet._

---

## DENISE

### Backlog

**SCRUM-31 — Customer Kiosk**

- **SCRUM-136 — Re-styling with Images**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-39 ✅ done
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Menu/cart items are re-styled with images so customers can visually identify items at a glance
    - Styling is consistent with the kiosk's overall visual design (SCRUM-39)

**SCRUM-114 — PR Reviews**

- **SCRUM-118 — Translation API PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-27, SCRUM-28, SCRUM-106, SCRUM-107, SCRUM-108, SCRUM-109, SCRUM-110, SCRUM-111
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the Machine Translation subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-119 — Written Materials**

- **SCRUM-124 — Product Backlog**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Product backlog table (id, description, priority, dependencies, story points, status) is current as of the end of the sprint
    - Pasted into `sprint2_materials_template.md`'s Product Backlog section as a real table, not a screenshot
  - Note: held for Meeting 4 along with the rest of the written materials — needs the sprint's final state, so it's not assigned until then.

- **SCRUM-125 — Sprint Backlog**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-124
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Sprint backlog table (story points, assignee, actual time spent, status) is current as of the end of the sprint
    - Includes the per-member completed-story-points summary table
    - Pasted into `sprint2_materials_template.md`'s Sprint Backlog section as a real table, not a screenshot
  - Note: held for Meeting 4 along with the rest of the written materials — needs the sprint's final state, so it's not assigned until then.

### Done by Meeting 1

**SCRUM-31 — Customer Kiosk**

- **SCRUM-129 — Review Past Features**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Project 2's customer-facing ordering features are reviewed and listed
    - Notes on which features carry over vs. get simplified/cut for this sprint's Customer Kiosk

### Done by Meeting 2

**SCRUM-98 — Carryover Sprint 1**

- **SCRUM-113 — Verify Manager Dashboard is Complete**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-99 ✅ done, SCRUM-112 ✅ done
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Manager Dashboard re-checked against the full rubric: view/add/update menu items, add ingredient, view/create reports, and at least one report as a visualization
    - Auto-generated reports (SCRUM-99) and the new ingredient feature (SCRUM-112) are confirmed working together with the existing Sprint 1 Manager Display features
    - Any bugs found are filed as GitHub issues

### Done by Meeting 3

**SCRUM-31 — Customer Kiosk**

- **SCRUM-38 — Customization screen (size, sugar, etc.)**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-34 ✅ done
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Customer can set applicable customization options (e.g. size, sugar/ice level) for an item before adding it to the cart
    - Selected customizations are carried through to the cart, order endpoint, and kitchen view
  - Note: reassigned from Elisa to Denise on 2026-11-04 in exchange for SCRUM-34, to keep story point totals even.

- **SCRUM-37 — Checkout + confirmation screen**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-35 ✅ done, SCRUM-36 ✅ done
  - Story points: 5
  - Est. time / Actual time: 2.5h / 2.5h
  - Acceptance criteria:
    - Customer can review the cart and confirm/submit the order from a checkout screen, POSTing to the existing `POST /api/orders` endpoint (same pattern as `cashier.js`'s `checkout()`)
    - After submission, a confirmation screen shows the finalized order (items, total, and an order reference)

- **SCRUM-39 — Kiosk visual design (theme, colors, large touch targets)**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Kiosk screens are aesthetically and interactively distinct from the Cashier Display specifically (different theme/layout/interaction style, not just themed to match the rest of the site) — rubric requires the two to be clearly different experiences
    - Touch targets are large enough for an unassisted, casual customer on a large public lobby kiosk
    - Keyboard-and-mouse input also works as an accessibility fallback alongside touch
    - Layout checked at large kiosk/tablet widths

- **SCRUM-93 — Payment Selection Feature**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-37 ✅ done
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Customer can choose a payment method (e.g. card, cash, gift card) as part of checkout
    - Selected payment method is recorded with the submitted order

- **SCRUM-135 — Tip Calculation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-37 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Customer can optionally add a tip as part of checkout
    - Submitted order total (sent to `POST /api/orders`) reflects the tip, not just the item subtotal

**SCRUM-19 — API: Translation on Customer Kiosk**

- **SCRUM-110 — Add API credentials to Render**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-109 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Translation API key is set in Render's Environment tab with production values
    - Production deployment can successfully call the translation API

### Done by Meeting 4

_None yet._

---

## WILL

### Backlog

**SCRUM-17 — Kitchen Display**

- **SCRUM-25 — New Orders Appear Automatically**
  - Status: [ ] To Do
  - Priority: High
  - Dependencies: SCRUM-24
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Newly submitted orders appear on the Kitchen Display without a manual page refresh
    - New orders are visually distinguishable from orders already being worked

- **SCRUM-94 — Recipe per Order**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-24
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Each open order on the Kitchen Display shows the recipe/prep instructions for the items in that order
    - Recipe details are specific to each item's customizations (e.g. size, sugar/ice level)

- **SCRUM-96 — UI Polishing**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-24
  - Story points: 2
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Layout follows conventions of a standard kitchen display system (e.g. a ticket/card per order laid out in a grid, not a dense table)
    - Kitchen Display's layout is legible at a glance from a distance (pseudo-private screen behind the counter, not handheld)
    - Visual style (colors, fonts, spacing) is consistent with the rest of the site
    - Open vs. aging vs. completed orders are visually distinguishable
    - All interactive elements are sized and spaced for touch input (familiar end user, touch-first screen)

**SCRUM-19 — API: Translation on Customer Kiosk**

- **SCRUM-111 — Test Translation**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-27, SCRUM-28, SCRUM-109, SCRUM-110
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Translation flow tested end-to-end on the Customer Kiosk (language selector → translated menu/UI text) in production
    - Translation API error-handling fallback (SCRUM-107) verified by simulating a failed/slow API call
    - Any bugs found are filed as GitHub issues

**SCRUM-119 — Written Materials**

- **SCRUM-127 — Sprint Test Plan**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Testing approach and acceptance criteria for each Sprint 2 backlog item are written up
    - Pasted into `sprint2_materials_template.md`'s Sprint Test Plan section
  - Note: held for Meeting 4 along with the rest of the written materials, rather than assigned for Meeting 2.

### Done by Meeting 1

**SCRUM-98 — Carryover Sprint 1**

- **SCRUM-132 — Move Cashier Selector Drop-Down to Top of Screen**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Cashier selector drop-down is repositioned to the top of the Cashier Display screen
    - Repositioning doesn't disrupt the existing order-entry/checkout touch layout

**SCRUM-17 — Kitchen Display**

- **SCRUM-133 — Make Kitchen Display Base Outline**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Base Kitchen Display page scaffolded (page shell, routing, layout grid for order tickets) with no real order data yet
    - Page loads and is reachable before any of the other Kitchen Display subtasks are built on top of it

### Done by Meeting 2

**SCRUM-17 — Kitchen Display**

- **SCRUM-24 — List Open Orders from the DB**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-133 (reads orders submitted via the Cashier Display / Customer Kiosk) ✅ done
  - Story points: 5
  - Est. time / Actual time: 2.5h / 3h
  - Acceptance criteria:
    - Kitchen Display shows all currently open (not-yet-completed) orders
    - Syncs with orders from every menu-ordering interface — Cashier Display and Customer Kiosk both appear, not just one source
    - Each listed order shows more than just the item list: order/ticket number, source (cashier vs. kiosk), submission time, and any customizations
    - Works on a kitchen-facing screen, no login friction beyond the existing OAuth gate

- **SCRUM-26 — Mark Order Complete**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-24
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.h
  - Acceptance criteria:
    - Kitchen staff can mark an open order as complete from the Kitchen Display via touch input (large enough tap target, no keyboard/mouse required)
    - Completed orders are removed from (or clearly separated from) the open-orders list

- **SCRUM-95 — Order Timer**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-24
  - Story points: 2
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Each open order shows how long it's been waiting since submission (e.g. a live elapsed-time counter)
    - Orders waiting past a reasonable threshold are visually flagged (e.g. color change) so kitchen staff can prioritize them

### Done by Meeting 3

_None yet._

### Done by Meeting 4

_None yet._

---

## ANDY

### Backlog

**SCRUM-31 — Customer Kiosk**

- **SCRUM-33 — Kiosk Testing**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-129, SCRUM-130, SCRUM-34, SCRUM-35, SCRUM-36, SCRUM-37, SCRUM-38, SCRUM-39, SCRUM-92, SCRUM-93
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Full kiosk order flow tested end-to-end: browse menu → customize → cart → checkout → payment selection → confirmation
    - Sold-out items verified unselectable; submitted order verified to show up correctly on the Kitchen Display and affect sales reporting/inventory
    - Checked on touch input and at large public kiosk widths; keyboard-and-mouse accessibility path also checked
    - Any bugs found are filed as GitHub issues

**SCRUM-20 — API: Weather display**

- **SCRUM-104 — Weather Display Visual Design**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-101
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Weather widget uses condition-appropriate icons (sunny, rainy, cloudy, etc.), not just text
    - Widget's theme/spacing matches the rest of the site and doesn't crowd the page it's placed on
    - Layout checked at desktop and mobile widths

- **SCRUM-105 — Weather-Based Menu Suggestion**
  - Status: [ ] To Do
  - Priority: Low
  - Dependencies: SCRUM-100, SCRUM-34 (needs menu data to suggest from)
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Based on current conditions (e.g. hot vs. cold), the UI suggests a relevant drink category (e.g. iced drinks when hot, hot drinks when cold)
    - Suggestion is clearly optional/dismissible and never blocks ordering

- **SCRUM-128 — Weather Caching / Rate-Limit Handling**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-100
  - Story points: 3
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - `GET /weather` responses are cached server-side for a short TTL (e.g. 10-15 min) instead of calling the external API on every request
    - Repeated requests within the TTL window are served from cache, keeping usage well under the external API's rate limit

**SCRUM-114 — PR Reviews**

- **SCRUM-116 — Customer Kiosk PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-129, SCRUM-130, SCRUM-34, SCRUM-35, SCRUM-36, SCRUM-37, SCRUM-38, SCRUM-39, SCRUM-92, SCRUM-93
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the Customer Kiosk subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-119 — Written Materials**

- **SCRUM-123 — Retrospective Summary**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - ~250-word retrospective covering what went right/wrong, process/backlog changes, and whether sprint goals were met
    - Pasted into `sprint2_materials_template.md`'s Retrospective Summary section
  - Note: held for Meeting 4 — a sprint retrospective needs the sprint's actual end state, so it's written up then along with the rest of the written materials.

### Done by Meeting 1

**SCRUM-98 — Carryover Sprint 1**

- **SCRUM-112 — Add Ingredient in Manager Dashboard**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-70 (Sprint 1 Manager Display menu item view)
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Manager can add a new ingredient (name, unit, starting stock quantity) to the inventory from the Manager Dashboard
    - New ingredient is immediately available to associate with menu items and to decrement via order submission (SCRUM-68)

- **SCRUM-131 — Edit Ingredient in Existing Item in Manager Dashboard**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-112
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Manager can edit the ingredients (and quantities) associated with an existing menu item from the Manager Dashboard
    - Updated ingredient associations persist and are reflected in inventory deduction the next time that item is ordered

### Done by Meeting 2

**SCRUM-20 — API: Weather display**

- **SCRUM-100 — Weather Endpoint: GET /weather**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - `GET /weather` fetches current conditions from a real external weather API (e.g. OpenWeather or Open-Meteo, per the rubric's suggested services) and returns them in a simplified JSON shape (e.g. temperature, condition, icon)
    - API key is stored in `.env` (not committed) and documented in `.env.example` (not needed if using a keyless API like Open-Meteo)

- **SCRUM-101 — Weather Display UI**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-100 ✅ done
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Current weather (temperature + condition, with an icon) is shown somewhere relevant in the UI, pulled from `GET /weather`
    - Styling is consistent with the rest of the site

### Done by Meeting 3

**SCRUM-20 — API: Weather display**

- **SCRUM-102 — Weather API Error Handling**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-100 ✅ done, SCRUM-101 ✅ done
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - If the external weather API is unavailable, slow, or rate-limited, the page still loads normally (no crash/blank state)
    - A sensible fallback (e.g. hidden widget or "weather unavailable" message) is shown instead of broken data
  - Note: `Server.java`'s `/weather` handler catches `IOException`/`InterruptedException` and returns a generic 502/503 "Weather temporarily unavailable" message while logging the real failure reason server-side only; kiosk keeps the existing nonblocking request + 15s timeout so the rest of the UI stays usable. Done alongside SCRUM-103 in the same PR (#22).

- **SCRUM-103 — Weather Location Setting**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-100 ✅ done
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Weather is fetched for the restaurant's actual location (configured via an env var/constant, not hardcoded coordinates in the request)
    - Wrong/missing location config fails gracefully instead of silently showing weather for the wrong place
  - Note: `RESTAURANT_LATITUDE`/`RESTAURANT_LONGITUDE` constants replaced with `WEATHER_LATITUDE`/`WEATHER_LONGITUDE` env vars (documented in `.env.example`); `WeatherService.endpointForLocation()` validates both are finite and in-range before building the request, otherwise throws so `/weather` returns its existing 502 fallback — never substitutes a different location. Done alongside SCRUM-102 in the same PR (#22).

### Done by Meeting 4

_None yet._

---

## ALAN

### Backlog

**SCRUM-19 — API: Translation on Customer Kiosk**

- **SCRUM-138 — Debugging Translation**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-27 ✅ done, SCRUM-28 ✅ done
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Bugs found in the translation flow (route, language selector, error handling) are identified and fixed
    - Translation works correctly across the kiosk's supported languages
  - Note: assigned at the end of Meeting 2, due by Meeting 3.

- **SCRUM-139 — Full Translation Done on Customer Kiosk**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-27 ✅ done, SCRUM-28 ✅ done, SCRUM-138
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - All kiosk menu/UI text (not just a partial subset) is translated when a language is selected
    - Verified complete across every kiosk screen, not just the menu
  - Note: assigned at the end of Meeting 2, due by Meeting 3.

### Done by Meeting 1

**SCRUM-98 — Carryover Sprint 1**

- **SCRUM-99 — Manager Reports auto-generate**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-73, SCRUM-74 (Sprint 1 Manager Display reports)
  - Story points: 3
  - Est. time / Actual time: 2.5h / 2.5h
  - Acceptance criteria:
    - Day-to-day manager reports are generated automatically (e.g. on a schedule or at day-end) instead of requiring a manual trigger every time
    - Auto-generated reports still show up in the existing reports view (SCRUM-73) and visualization (SCRUM-75)

### Done by Meeting 2

**SCRUM-19 — API: Translation on Customer Kiosk**

- **SCRUM-27 — Translation: Express route that calls the translation API**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Express route (e.g. `POST /translate`) accepts text + a target language and calls a real external translation API (e.g. Google Translate, DeepL API, or Lara Translation, per the rubric's suggested services)
    - Returns the translated text in a simplified JSON shape; API key stored in `.env` (not committed) and documented in `.env.example`

- **SCRUM-109 — Acquire API credentials**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - API key for a real external translation API is obtained
    - Credentials stored in `.env` (not committed) and documented in `.env.example`

- **SCRUM-108 — Language Selector Visual Design**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-28
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Language selector is touch-friendly (large tap targets) and consistent with the kiosk's overall visual design (SCRUM-39)
    - Currently-selected language is clearly indicated
  - Note: finished ahead of schedule — Alan completed this before Meeting 2, despite SCRUM-28 (its listed dependency) not being done yet.

### Done by Meeting 3

**SCRUM-19 — API: Translation on Customer Kiosk**

- **SCRUM-28 — Translation: language selector**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-27 ✅ done
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Customer can pick a language from a selector on the Kiosk
    - Menu/UI text is translated via the `/translate` route and re-renders in the selected language without a full page reload

- **SCRUM-107 — Translation API Error Handling**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-27 ✅ done, SCRUM-28 ✅ done
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - If the translation API is unavailable, slow, or rate-limited, the kiosk falls back to the original (untranslated) text instead of breaking
    - A clear but unobtrusive indicator shows the translation failed, without blocking ordering

### Done by Meeting 4

**SCRUM-19 — API: Translation on Customer Kiosk**

- **SCRUM-106 — Translation Caching**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-27 ✅ done
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Previously translated text/language pairs are cached instead of re-calling the translation API every time
    - Switching back to a previously-selected language is instant (served from cache)

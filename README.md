# Boba Wizards Tea House POS — Web App (Project 3)

One Java (Javalin) server that serves every view and the JSON API.

**Live site:** https://project3-team31.onrender.com (Render)

| URL | View |
|---|---|
| `/` | Portal Hub |
| `/cashier.html` | Cashier Screen (working) |
| `/kiosk.html` | Customer Kiosk (menu, customization, checkout, payment; SCRUM-31) |
| `/manager.html` | Manager Dashboard (reports, menu, inventory) |
| `/kitchen.html` | Kitchen Display (open orders; SCRUM-24) |
| `/login.html` | Google sign-in (SCRUM-18) |

API routes (in `src/main/java/Server.java`):

| Route | Returns |
|---|---|
| `GET /api/health` | `{"status":"ok"}` |
| `GET /weather` | current restaurant weather; public, no sign-in required |
| `GET /api/menu` | drinks |
| `POST /api/menu` | creates a drink and ingredient links; requires sign-in; returns the created drink (201) |
| `PATCH /api/menu/{id}` | updates name, price, and optional replacement `ingredientIds`; requires sign-in |
| `GET /api/menu/{id}/recipe` | returns saved ingredient IDs; requires sign-in |
| `GET /api/inventory` | ingredient choices; requires sign-in |
| `POST /api/inventory` | creates an ingredient from `name` and whole-serving `stock`; requires sign-in; returns the created ingredient (201) |
| `GET /api/options` | sweetness, ice levels, toppings, employees |
| `POST /translate` | translates kiosk strings through DeepL; requires `DEEPL_AUTH_KEY` |
| `POST /api/orders` | saves an order from `source` `cashier` or `kiosk` (default `cashier`) with optional `paymentMethod` (`card`, `cash`, `gift_card`; required for kiosk); returns `{"orderId": n}` |
| `GET /api/kitchen/orders?view=active\|completed` | Kitchen Display tickets; requires sign-in |
| `GET /oauth/login` | redirects to Google's consent screen |
| `GET /oauth/callback` | handles Google's redirect, signs the user in |
| `GET /oauth/logout` | clears the session |
| `GET /api/me` | signed-in user's `{email, name}`, or 401 |

`src/main/java/database.java` reuses the JavaFX query code, with the connection
URL read from `DB_URL` and inventory deduction added to web checkout.

## Checkout inventory (SCRUM-68)

Checkout saves sales and deducts inventory in one transaction. Each drink uses:

- One unit of every ingredient and supply linked through `drink_ingredient`.
- One extra unit for each selected topping, even when already in the recipe.
- One sugar-syrup unit for nonzero sweetness; none for 0%.
- One ice unit for Less or Regular ice; none for No Ice.

Sweetness and ice use their configured inventory links; a null link consumes
nothing. Quantities are whole servings, not proportional to the selected level.
Requirements are totaled across the order. Conditional stock updates prevent
overselling during concurrent checkout. Insufficient stock or a save failure
rolls back all stock changes and sales inserts; the cashier retains the cart.
This change does not add inventory deduction to the legacy JavaFX application.
Product-usage reports still estimate recipe ingredients only, excluding extras.

### Manual verification

Use a development database with the existing schema and known stock. These
checkout checks write sales and consume stock; do not run them on the shared
database without approval. Do not reseed or run destructive setup scripts.

1. Record stock for a drink's recipe, selected toppings, sugar syrup, and ice.
2. Check out two drinks sharing ingredients, including a topping already in
   one recipe. Verify aggregated stock deductions and matching `sales_history`
   and `sale_topping` records under the returned order id.
3. Compare orders with 0% versus nonzero sweetness, and No Ice versus Less or
   Regular ice. Verify the rules above.
4. Attempt an order requiring more than available stock. Verify an error,
   unchanged stock for every ingredient, no new sales/toppings, and retained cart.
5. On isolated test data, submit competing orders for the last available stock.
   Verify that only orders with enough stock succeed and stock never goes negative.
6. To verify rollback after deduction, use a development-only failure fixture
   that rejects a sales insert. Verify neither stock nor sales changes persist.

Build validation: run `mvn package` from `web/`. No automated database tests
are included; the checks above require a configured development database.

## Adding menu items (SCRUM-71)

In Manager Dashboard, enter a name, category, and price (0.00–999.99, at most
two decimal places). Select at least one recipe ingredient or supply, including
packaging that checkout should consume, then choose **Add menu item**. The
drink and ingredient links save together, and the menu table refreshes.
Extra toppings, sweetness, and ice are still chosen at checkout.

Manual checks on an approved development database:

- Add a uniquely named drink and verify it appears immediately, persists after
  reloading, and appears in Cashier after reloading that page.
- Verify blank fields, negative/out-of-range prices, excessive decimal places,
  and missing ingredients are rejected. Duplicate names should show an error
  without creating a second drink. Server-side duplicate matching follows the
  database's case-sensitive unique-name constraint.
- Verify selected links in `drink_ingredient` and check out the new drink to
  confirm linked stock is deducted. These checks write database records.
- While signed out, verify the two new routes return 401 without changes.

Access uses the existing signed-in staff session; separate manager roles are
not currently modeled. No schema migration or JavaFX changes are required.

## Updating menu items (SCRUM-72)

Choose **Edit** beside a drink in Manager Dashboard, change its name and/or
price, and select **Save changes**. The table refreshes after saving. **Cancel**
closes the form without writing changes. Category, stock, and historical sale
prices are preserved. Recipe editing is described below (SCRUM-131).
Prices follow the same limits as creation.

On an approved development database, verify name-only, price-only, and combined
changes persist after reloading. Try blank names, invalid prices, and a duplicate
name; rejected updates must preserve the original record and keep the form open.
Verify Cancel performs no write, missing ids return 404, and signed-out requests
return 401. Reload Cashier to see current menu values; checkout uses current
server prices. Separate manager roles and concurrent-edit conflict detection
are not implemented; the latest successful update wins.

## Weather endpoint (SCRUM-100)

`GET /weather` calls [Open-Meteo](https://open-meteo.com/en/docs) for current
conditions at restaurant coordinates `30.6214971, -96.3401547`. These are named
constants in `WeatherService.java`; configurable location settings are deferred
to SCRUM-103. No API key or additional environment variables are required.

Example response (values are illustrative):

```json
{"temperature":78.2,"unit":"°F","condition":"Partly cloudy","weatherCode":2,"icon":"partly-cloudy-day"}
```

`weatherCode` is the provider's WMO code. `icon` is a semantic identifier for
the future weather UI, not an image URL. Identifiers are `sun`, `moon`,
`partly-cloudy-day`, `partly-cloudy-night`, `cloud`, `fog`, `rain`, `snow`,
`thunderstorm`, and `unknown`. Unrecognized codes return condition `Unknown`
and icon `unknown`. A UI displaying these results should credit
[Weather data by Open-Meteo.com](https://open-meteo.com/).

Provider connection timeout is 5 seconds and request timeout is 10 seconds.
Failed requests or invalid provider data return HTTP 502 with
`{"error":"Weather temporarily unavailable"}`; interrupted requests return
503. No database access is performed by this endpoint. Each request fetches
fresh provider data; caching belongs to SCRUM-128. UI work belongs to SCRUM-101.

Manual verification:

1. Run `mvn package` and start the app using the existing local configuration.
2. While signed out, open `http://localhost:7070/weather`. Verify HTTP 200,
   a numeric temperature, unit `°F`, condition, weather code, and icon identifier.
3. Compare the result with Open-Meteo's current response for the coordinates
   above; weather values change over time.
4. With outbound access to the weather provider blocked in a local test
   environment, verify a JSON 502 response rather than a Google sign-in error.
## Kitchen Display: open orders (SCRUM-24)

Every order gets one row in the `orders` table: `order_id`, `source`
(`cashier` or `kiosk`), `payment_method` (`card`, `cash`, or `gift_card`; SCRUM-93),
`created_at`, and `completed_at` (NULL means the order is active on the
Kitchen Display). `database.insertOrder` creates this row first, inside the
existing checkout transaction, and it supplies the order number. A failed
checkout leaves no ticket behind. The drinks stay in `sales_history` and
`sale_topping` as before, linked by `order_id`.

### Sending orders from the Customer Kiosk

The kiosk POSTs to `/api/orders` with `source: 'kiosk'`, a `paymentMethod`,
and no `employeeId` (SCRUM-36):

```json
{
  "source": "kiosk",
  "paymentMethod": "card",
  "items": [{ "drinkId": 4, "iceLevelId": 2, "sweetnessId": 3, "toppingIds": [1, 5] }]
}
```

The returned `orderId` is the ticket number shown on the Kitchen Display and on
the kiosk confirmation screen (SCRUM-37). Kiosk orders need nothing else to
appear in the kitchen; only `source` matters to the Kitchen Display.

### Ticket data

`GET /api/kitchen/orders?view=active` returns open orders, oldest first.
`view=completed` returns orders completed today, newest first. Each ticket:

```json
{
  "orderId": 171609, "source": "cashier",
  "createdAt": "2026-11-06T14:32:07", "completedAt": null, "ageSeconds": 95,
  "items": [
    { "saleId": 171620, "drinkId": 4, "drink": "Taro Milk Tea",
      "sweetness": 50, "ice": "Less", "toppings": ["Boba", "Pudding"] }
  ]
}
```

`ageSeconds` is measured by the database, so the page works out when the
order was placed (and later, SCRUM-95's timer) without relying on the screen's
clock or time zone. `drinkId` is included for recipe lookups (SCRUM-94).
In `kitchen.js`, `loadOrders()` is the single function that loads tickets.
SCRUM-25 (live updates) and SCRUM-26 (mark complete) should call it.

### Database migration status

- `sql_scripts/add_orders_table.sql` has been run on the shared database. It
  created `orders` and backfilled one row per existing order, all marked
  completed so history never appears as active tickets.
- **Not yet done:** a foreign key from `sales_history.order_id` to
  `orders(order_id)`. It must be added only *after* this code is deployed;
  otherwise every checkout from older running code fails. That script will
  also backfill any orders placed between the migration and the deploy.
- `sql_scripts/tables.sql` does not include `orders` yet. Do not rebuild the
  database from it without adding the table first, or checkout will fail.

### Manual verification

These checks place real orders, which write sales and deduct stock on the
shared database. Use inexpensive drinks and note the order numbers.

1. Sign in and place a Cashier order with several drinks, including one with
   multiple toppings, one with no toppings, 0% sweetness, and No Ice. Reload
   `/kitchen.html`: the ticket shows the order number, a Cashier badge, the
   time placed, and each drink's customizations.
2. POST an order with `source: 'kiosk'` (for example from the browser console)
   and confirm the ticket shows a Kiosk badge.
3. Verify `source: 'other'` returns 400 and that an out-of-stock order returns
   an error without creating a ticket.
4. While signed out, `GET /api/kitchen/orders` must return 401.
5. With more than 8 open orders, verify the page controls.
6. The Completed view stays empty until SCRUM-26 adds marking orders complete.

The Kitchen Display does not refresh on its own yet (SCRUM-25); reload the
page to see new orders.

## Weather display (SCRUM-101)

The Customer Kiosk (`/kiosk.html`) shows a weather card above its existing
content. `weather.js` fetches `/weather` once on page load and displays the
rounded Fahrenheit temperature, condition text, and a matching weather symbol.
Symbols use the device's emoji font; condition text provides the meaning even
when a symbol looks different across devices. The card includes Open-Meteo
attribution and uses the existing shared theme. No API key is required.

While the request is pending, the card says "Loading weather…". Failed,
invalid, or stalled responses show "Weather temporarily unavailable." without
blocking the rest of the kiosk. The browser request times out after 15 seconds.
There is no polling or automatic retry; reload the page to fetch again.

Manual verification:

1. From `web/`, run `mvn package`, stop the old server, and start
   `java -jar .\target\app.jar`.
2. Open `http://localhost:7070/kiosk.html` while signed out. Verify temperature,
   condition, a weather symbol, and the provider attribution are visible.
3. Compare with `/weather`; the displayed temperature is rounded to a whole
   degree. Verify the browser Network panel shows a request to `/weather`.
4. Block `/weather` in browser developer tools and reload. Verify the unavailable
   message appears and the rest of the page remains usable. Unblock it afterward.
5. Check desktop and narrow mobile widths, and use Tab to reach the attribution
   link. Confirm the card wraps without overlapping the kiosk content.

## Customer Kiosk (SCRUM-31)

`/kiosk.html` is a public, self-serve ordering screen (no sign-in). Files:
`kiosk.html`, `kiosk.js`, and `kiosk.css`, plus the shared `style.css` and
`weather.js`.

### Flow

1. **Menu (SCRUM-34, SCRUM-92):** category tabs across the top and large drink
   tiles from `GET /api/menu`. Drinks marked sold out on the Manager Dashboard
   are greyed out and can't be added.
2. **Customization (SCRUM-38):** tapping a drink opens a `<dialog>` sheet with
   sweetness, ice, and toppings from `GET /api/options`. Defaults match the
   Cashier Screen (100% sweetness, last ice option). The price updates as
   toppings are picked. Esc, Cancel, or tapping the backdrop closes it.
3. **Cart (SCRUM-35):** identical drinks (same options) merge into one line with
   a quantity. Tapping a line reopens the sheet to edit it; +/−/✕ change or
   remove it.
4. **Checkout (SCRUM-37, SCRUM-93):** a review screen lists each drink with its
   options and the total. The customer picks Card, Cash, or Gift card; "Place
   order" stays disabled until they do. A quantity of 2 is sent as two items.
5. **Confirmation (SCRUM-37):** shows the order number, items, total, and payment
   method, with a note for cash or gift card ("pay at the counter"). It returns
   to the menu after 30 seconds so the next customer starts fresh.

### Payment method (SCRUM-93)

`Server.OrderRequest.paymentMethod` must be `card`, `cash`, or `gift_card`.
Kiosk orders without it get a 400; Cashier orders may omit it, so the Cashier
checkout is unchanged. `database.insertOrder` saves it to `orders.payment_method`.
The column was created by `sql_scripts/add_orders_table.sql`;
`sql_scripts/add_payment_method.sql` is an `ADD COLUMN IF NOT EXISTS` safety net
for any database created before that.

### Design (SCRUM-39)

`kiosk.css` is scoped to `body.kiosk`, so other screens are unaffected. It keeps
the shared pastel palette; the kiosk differs from the Cashier through its
interaction style (top tabs, large tiles, customization sheet, full-screen
checkout steps). Touch targets are 48–76px, focus rings are visible for keyboard
use, and the layout collapses to one column below 1000px.

### Translation

Static kiosk text uses `data-translate` and is translated by the language picker
(SCRUM-28). The kiosk has 27 translatable strings, so `MAX_TRANSLATION_TEXTS` in
`Server.java` is 40. Text built in JavaScript (drink names, cart details, status
messages) is not translated.

### Manual verification

These checks place real orders on the shared database. Keep them small and mark
them complete on the Kitchen Display afterward.

1. Open `http://localhost:7070/kiosk.html` while signed out. The menu loads and
   sold-out drinks are greyed out.
2. Customize a drink (50% sweetness, Less ice, one topping) and add it. Add the
   same drink again: the cart shows one line with quantity 2.
3. Tap the cart line, change a topping, and save. The line and total update.
4. Check out. "Place order" is disabled until a payment method is picked.
5. Place the order. The confirmation shows the order number, items, total, and
   payment method, then returns to the menu after 30 seconds.
6. Sign in and open `/kitchen.html`: the ticket shows a Kiosk badge and each
   drink's options.
7. In psql: `SELECT order_id, source, payment_method FROM orders ORDER BY order_id DESC LIMIT 3;`
8. Check keyboard-only use (Tab, Enter, Esc) and tablet/phone widths with no
   horizontal scroll.

## Configuration

The app reads `DB_URL`, `DB_USER`, `DB_PASSWORD`, `GOOGLE_CLIENT_ID`,
`GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI`, `ALLOWED_EMAILS`,
`DEEPL_AUTH_KEY`, and
optionally `PORT` from the process environment. For local development, it
also reads these values from `web/.env`; real environment variables take
precedence. Keep `.env` private and do not commit it. Values may be
unquoted or wrapped in matching single or double quotes. `PORT` defaults to
7070 locally and is set automatically by Render.

The kiosk sends text to the Java server, which calls DeepL; never put the
DeepL key in browser code. Use the DeepL API Free key in `.env` for the Free
endpoint.

`ALLOWED_EMAILS` is a comma-separated allowlist (case-insensitive) of the
only Google accounts permitted to sign in; anyone else gets a 403 at
`/oauth/callback`.

## Run locally

Requires Java 21 and Maven. From the `web` directory, build and run:

```powershell
mvn package
java -jar .\target\app.jar
```

The app automatically reads `.env` when launched from the `web` directory.
Open http://localhost:7070.

## Deploy on Render

The app is live at https://project3-team31.onrender.com. Render redeploys it from
the repo; the steps below are for setting up a new service.

1. Push to the class org repo on GitHub.
2. Render dashboard → **New → Web Service** → connect the repo.
3. Settings:
   - **Root Directory:** `web`
   - **Language / Runtime:** Docker (Render finds `web/Dockerfile`)
   - **Instance type:** Free
4. **Environment:** add `DB_URL`, `DB_USER`, `DB_PASSWORD`.
5. **Deploy.** The first build takes a few minutes. When it is done,
   open the live portal link: https://project3-team31.onrender.com

Every push to `main` redeploys automatically.

Free services sleep after ~15 minutes idle; the first request afterwards takes
30–60 seconds. Open the site shortly before a demo.

## Adding a view

1. Add the page in `src/main/resources/public/` (copy `kiosk.html` as a start).
2. Add any routes it needs in `Server.java`, calling methods in `database.java`.
3. Link it from `index.html` if it isn't already.

## Add an ingredient (SCRUM-112)

In Manager Dashboard > Menu items, use Add ingredient to enter a name and
starting stock. The unit is fixed to whole servings; zero stock is allowed.
After saving, ingredient choices refresh without clearing existing selections.
Select the new ingredient when creating a menu item to use the existing
checkout deduction of one serving per linked ingredient per drink.
No schema migration is required. Existing ingredient names are unique.

Manual verification (use a disposable test database for writes):
1. Sign in, add a uniquely named ingredient, and confirm it appears in choices.
2. Refresh the page to confirm it persisted; check that existing selections
   survive adding another ingredient without a page refresh.
3. Try blank names, negative/fractional stock, and a duplicate name; verify
   errors do not clear the entered values. Zero starting stock should work.
4. Create a test menu item linked to the new ingredient with positive stock,
   submit an order, and confirm stock decreases by one serving per drink.
5. Without signing in, POST /api/inventory must return 401 and insert nothing.
6. Check the form with keyboard input and at narrow and desktop widths.

## Edit recipe ingredients (SCRUM-131)

No database migration is required. Recipes use the existing `drink_ingredient`
links, and each linked ingredient or supply always uses one serving per drink.

In Manager Dashboard, choose Edit beside an existing item. Its saved recipe
loads alongside all available inventory ingredients. Check ingredients to add
them or uncheck to remove them, then Save changes. At least one
ingredient is required. Cancel discards edits. Reopen the editor to load newly
created inventory ingredients. Ingredient quantities are not configurable.

`GET /api/menu/{id}/recipe` returns an ingredient ID array, such as `[1, 2]`.
`PATCH /api/menu/{id}` accepts `name`, `price`, and optional `ingredientIds`,
such as `{"name":"Milk Tea","price":4.50,"ingredientIds":[1,2]}`.
Omitting/null `ingredientIds` preserves existing links for older clients;
an empty list is rejected. Updates to details and recipe commit together;
invalid or missing ingredients roll the whole update back. Category is preserved.
Checkout totals one serving per linked ingredient across all ordered drinks;
selected extras still add one serving apiece. Insufficient stock rolls back
the order as before.
Concurrent edits use the latest successful save; no edit conflict detection.

Manual verification on an approved disposable test database:
1. Edit a drink: remove an ingredient, add another, and save.
   Reopen and reload the page to verify persistence, including name/price edits.
2. Cancel an edit and confirm no changes persist. Try an empty ingredient list,
   null/nonpositive IDs, duplicate IDs, and nonexistent IDs
   through the API. Verify errors preserve both the recipe and item details.
3. Order two copies of the drink and another drink sharing the ingredient;
   confirm one serving per drink is deducted for each linked ingredient and
   the removed ingredient is no longer deducted. Include an extra topping
   also in the recipe and verify it adds one more serving per selected topping.
4. With insufficient stock, verify no sales or inventory changes are saved.
5. Verify signed-out recipe GET/PATCH return 401; nonexistent drinks return 404.
   Send a name/price-only PATCH and confirm the recipe stays unchanged.
6. Check keyboard input, narrow/desktop widths, loading/error states, and quick
   switching between Edit buttons; stale responses must not replace the editor.

## Team contributions

Completed Project 3 work by team member, from the Jira board and commit history
(as of Sprint 2). Ticket numbers are Jira keys.

| Team member | Contributions |
|---|---|
| **Denise Zonoz** | **Deployment and setup:** base program outline (SCRUM-52), deployed the site on Render (SCRUM-53), manages Render environment variables (SCRUM-84); user story planning and task assigning (SCRUM-40, 42). **Portal Hub:** base hub (SCRUM-55) and UI polish (SCRUM-56). **Customer Kiosk:** customization sheet (SCRUM-38), checkout and confirmation screens (SCRUM-37), payment selection, including the `paymentMethod` API and database field (SCRUM-93), kiosk visual design (SCRUM-39), review of past kiosk features (SCRUM-129). **Reviews and testing:** Google OAuth testing and PR review (SCRUM-60, 80), Manager Dashboard verification (SCRUM-113). User study report template. |
| **Elisa Bibb** | **Project setup:** GitHub repo (SCRUM-41), Jira board planning and subtask assigning (SCRUM-76, 77), archived old code (SCRUM-54), Portal Hub testing (SCRUM-57). **Google OAuth login (SCRUM-18):** backend and frontend (SCRUM-58, 59, 61), session ID rotation (SCRUM-81), email allowlist (SCRUM-82), signed-in user badge (SCRUM-83), sign-out (SCRUM-85). **Customer Kiosk:** base kiosk screen (SCRUM-130), category tabs (SCRUM-34), cart (SCRUM-35), kiosk orders without an employee (SCRUM-36), sold-out feature with the Manager Dashboard toggle (SCRUM-92). **Written materials:** meeting documentation and materials, sprint planning, product/sprint backlogs, sprint TODOs in the repo. **PR reviews:** Cashier Display, Manager Dashboard (SCRUM-79, 115). |
| **Will Wittman** | **Cashier Display (SCRUM-29):** order entry UI (SCRUM-66), editing items in the current order (SCRUM-62), order summary after checkout (SCRUM-65), styling (SCRUM-63), cashier selector moved to the top (SCRUM-132). **Kitchen Display:** base outline (SCRUM-133), open orders from the new `orders` table (SCRUM-24). **Written materials:** Sprint 1 test plan (SCRUM-90), Jira status and time logging (SCRUM-50). |
| **Andy Chen** | **Checkout:** submit order (SCRUM-67) and atomic inventory deduction (SCRUM-68). **Manager Dashboard menu:** view, add, and update menu items (SCRUM-70, 71, 72), add ingredients (SCRUM-112), edit recipe ingredients (SCRUM-131). **Weather:** `GET /weather` endpoint (SCRUM-100) and the kiosk weather card (SCRUM-101). **Written materials:** retrospective summary and burndown charts (SCRUM-86, 89). |
| **Alan Conde** | **Manager Dashboard (SCRUM-30):** dashboard structure and review of existing features (SCRUM-64), view/create reports and visualizations (SCRUM-73, 74, 75), auto-generated reports with a daily view (SCRUM-99), separate menu items tab. **Kiosk translation (SCRUM-19):** DeepL translation route (SCRUM-27), language selector (SCRUM-28) and its design (SCRUM-108), API credentials (SCRUM-109), error handling (SCRUM-107), caching (SCRUM-106). |

Update this table as tickets close.

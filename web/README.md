# Boba Wizards Tea House POS — Web App (Project 3)

One Java (Javalin) server that serves every view and the JSON API.

| URL | View |
|---|---|
| `/` | Portal Hub |
| `/cashier.html` | Cashier Screen (working) |
| `/kiosk.html` | Customer Kiosk (placeholder) |
| `/manager.html` | Manager Dashboard (placeholder) |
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
| `POST /api/orders` | saves an order from `source` `cashier` or `kiosk` (default `cashier`); returns `{"orderId": n}` |
| `GET /api/kitchen/orders?view=active\|completed` | Kitchen Display tickets; requires sign-in |
| `POST /api/kitchen/orders/{id}/complete` | marks an order complete (repeat calls also succeed); 404 if no such order; requires sign-in |
| `GET /api/kitchen/stream` | live Kitchen Display events (`order-created`, `order-completed`) over Server-Sent Events; requires sign-in |
| `GET /oauth/login` | redirects to Google's consent screen |
| `GET /oauth/callback` | handles Google's redirect, signs the user in |
| `GET /oauth/logout` | clears the session |
| `GET /api/me` | signed-in user's `{email, name}`, or 401 |
| `GET /oauth/login?for=kiosk` | customer Google sign-in for the loyalty program (any Google account) |
| `GET /api/loyalty` | signed-in kiosk customer's points, tier, and reward status, or `{"signedIn": false}` |
| `POST /api/loyalty/logout` | signs the kiosk customer out of rewards (staff session untouched) |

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

## Weather endpoint (SCRUM-100, SCRUM-188)

`GET /weather` uses the latest station observation from the
[National Weather Service](https://www.weather.gov/documentation/services-web-api).
The service looks up a nearby station for the U.S. restaurant location configured by `WEATHER_LATITUDE` and
`WEATHER_LONGITUDE` (SCRUM-103). Set both in your local `web/.env` or the deployed
service's environment settings on Render, then restart/redeploy the service.
The example values `30.6214971, -96.3401547` preserve the previous College Station
location; verify these coordinates match your restaurant. No API key is required.
Latitude must be finite and between -90 and 90; longitude between -180 and 180.
Missing, blank, nonnumeric, or out-of-range settings make only weather unavailable,
without preventing server startup or substituting a different location. Valid but
incorrect coordinates cannot be detected automatically; confirm them on a map.

Example response (values are illustrative):

```json
{"temperature":78.2,"unit":"°F","condition":"Partly cloudy","weatherCode":2,"icon":"partly-cloudy-day"}
```

`weatherCode` maps the NWS description to a WMO-style code (`-1` for unrecognized
conditions). The kiosk uses the `icon` identifier to select its symbol.
Identifiers are `sun`, `moon`,
`partly-cloudy-day`, `partly-cloudy-night`, `cloud`, `fog`, `rain`, `snow`,
`thunderstorm`, and `unknown`. The `condition` field contains the NWS description.

Each provider request has a 4-second timeout. Initial station discovery can take
two requests before the observation request.
Failed requests or invalid provider data return HTTP 502 with
`{"error":"Weather temporarily unavailable"}`; interrupted requests return
503. This endpoint does not access the database. See SCRUM-128 below for cache behavior.

SCRUM-102 uses the existing nonblocking kiosk request and 15-second browser timeout.
Provider errors (including rate limiting), request timeouts, malformed data, and
invalid location configuration show "Weather temporarily unavailable." while the
rest of the kiosk remains usable. The server logs the failure reason for diagnosis;
the public response contains only the generic message.

Manual verification:

1. Run `mvn package` and start the app using the existing local configuration.
2. While signed out, open `http://localhost:7070/weather`. Verify HTTP 200,
   a numeric temperature, unit `°F`, condition, weather code, and icon identifier.
3. Compare the result with the latest NWS observation for the nearby station.
   For the example College Station coordinates, use
   [KCLL's latest observation](https://api.weather.gov/stations/KCLL/observations/latest)
   and convert its temperature from Celsius to Fahrenheit. After deploying to
   Render, repeat the check against the hosted `/weather` endpoint and open the kiosk.
4. With outbound access to the weather provider blocked in a local test
   environment, verify a JSON 502 response rather than a Google sign-in error.
5. Remove either location setting, or try a blank value, `abc`, `NaN`, latitude
   `91`, or longitude `181`. Restart the server and verify `/api/health` still works,
   `/weather` returns the generic 502, and the kiosk remains usable with its fallback.
6. Restore both valid settings and restart. Block `/weather` in browser developer
   tools, then reload the kiosk. Verify the fallback and that menu interaction works.
   Also simulate an HTTP 429, malformed JSON, and a request delayed beyond 15 seconds
   using a local mock/response override; each should show the same fallback.
## Kitchen Display: open orders (SCRUM-24)

Every order gets one row in the `orders` table: `order_id`, `source`
(`cashier` or `kiosk`), `payment_method` (reserved for SCRUM-93),
`created_at`, and `completed_at` (NULL means the order is active on the
Kitchen Display). `database.insertOrder` creates this row first, inside the
existing checkout transaction, and it supplies the order number. A failed
checkout leaves no ticket behind. The drinks stay in `sales_history` and
`sale_topping` as before, linked by `order_id`.

### Sending orders from the Customer Kiosk

POST to `/api/orders` with the same body the Cashier sends, plus
`source: 'kiosk'`:

```json
{
  "employeeId": 1,
  "source": "kiosk",
  "items": [{ "drinkId": 4, "iceLevelId": 2, "sweetnessId": 3, "toppingIds": [1, 5] }]
}
```

The returned `orderId` is the ticket number shown on the Kitchen Display, so the
kiosk confirmation screen (SCRUM-37) should show the same number. Kiosk orders
need nothing else to appear in the kitchen. How `employeeId` works for kiosk
orders is SCRUM-36; only `source` matters to the Kitchen Display.

### Ticket data

`GET /api/kitchen/orders?view=active` returns open orders, oldest first.
`view=completed` returns orders completed today, newest first. Each ticket:

```json
{
  "orderId": 171609, "source": "cashier",
  "createdAt": "2026-11-06T14:32:07", "completedAt": null,
  "ageSeconds": 95, "completedAgeSeconds": null,
  "items": [
    { "saleId": 171620, "drinkId": 6, "drink": "Taro Pearl Milk Tea", "category": "Milk Tea",
      "sweetness": 50, "ice": "Less", "toppings": ["Pudding"],
      "ingredients": ["Whole Milk", "Taro Powder", "Pearls", "Cup", "Sealing Film", "Boba Straw", "Napkin"] }
  ]
}
```

`ageSeconds` and `completedAgeSeconds` (null while the order is open) are
measured by the database, so the page works out when the order was placed and
completed (and later, SCRUM-95's timer) without relying on the screen's clock
or time zone. `toppings` are the extras the customer added; `category` and
`ingredients` (the drink's linked inventory items) let the Kitchen Display build
standard steps for drinks without a written recipe (SCRUM-94).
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

## Kitchen Display: mark order complete (SCRUM-26)

Each active ticket has a green **Complete Order** button at the bottom, sized
for touch. Tapping it calls `POST /api/kitchen/orders/{id}/complete`, which sets
`orders.completed_at`, then reloads the tickets: the order leaves Active and
appears at the top of Completed. Completed tickets show **Completed at**, the
time, and how long the order took ("Made in 4:12"). The footer is colored by
that prep time, using the same thresholds as the wait timer (SCRUM-95): green
under 5 minutes, yellow from 5 to 10, and red at 10 or more (also labeled
"Late"). The Completed view lists orders completed today (by the database's
date).

Completing an order that is already complete succeeds and keeps the original
completion time, so a double tap or a second kitchen screen is harmless. While
the request is in flight the button is disabled; if it fails, the button comes
back with an error message on the ticket. Completing does not change sales or
inventory. There is no undo.

Manual verification (this writes `completed_at` on the shared database):

1. Sign in, open `/kitchen.html`, and tap **Complete Order** on an active
   ticket. It leaves Active, and Completed shows it with the correct time.
2. With two kitchen tabs open, complete an order in one. The other tab moves
   it to Completed on its own (SCRUM-25), and tapping the button again anywhere
   still succeeds with the first completion time kept.
3. While signed out, the complete route must return 401. A nonexistent order id
   returns 404, and a non-numeric id returns 400.
4. On a touch screen, confirm the button is easy to hit and the page controls
   still work when completing the last ticket on a page.

## Kitchen Display: order timers (SCRUM-95)

Each active ticket shows how long the order has been waiting, updated every
second (`0:42`, `12:05`, or `1:03:27` past an hour). Thresholds are set in
`AGING` at the top of `kitchen.js`:

| Wait | Ticket |
|---|---|
| under 5 minutes | neutral timer, labeled "Waiting"; green Complete Order button |
| 5 to 10 minutes | yellow timer, yellow ring, and yellow button, labeled "Waiting" |
| 10 minutes or more | red timer, red ring, and red button, labeled "Late" |

All Kitchen Display text (tickets, buttons, order numbers, the clock, and the
recipe pop-up) uses the site's serif display font, the same font as the page
header and headings across the site.

The wait is measured from the database's `ageSeconds`, so it is correct even if
the server and kitchen screen clocks or time zones differ. Timers update in
place without re-rendering tickets, so they never interrupt a tap on Complete
Order. Completed tickets show their completion time instead of a timer. No
server or database changes were needed.

Manual verification:

1. Place an order and open `/kitchen.html`: the timer starts near `0:00` and
   counts up every second.
2. Temporarily lower `AGING` (for example 30 and 60 seconds) to watch a ticket
   turn yellow and then red with the "Late" label; restore the values after.
3. Reload the page: timers continue from the order's real age, not from zero.
4. Complete a ticket: it moves to Completed with no timer.

## Kitchen Display: new orders appear automatically (SCRUM-25)

Open Kitchen Displays receive live updates over Server-Sent Events from
`GET /api/kitchen/stream` (`KitchenEvents.java`). When the Cashier or Kiosk
saves an order, `POST /api/orders` sends `order-created` after the order is
committed. When any kitchen screen completes an order, the complete route sends
`order-completed`. Each screen then reloads its tickets from
`/api/kitchen/orders`. Events only signal that something changed, so a missed
event can't leave a screen with wrong data.

- **NEW highlight:** an order that arrives while the page is open gets a rose
  ring and a **NEW** badge for about a minute, or until someone taps the ticket.
  Orders already open when the page loads are not highlighted.
- **Counts:** the view buttons read `Active (n)` and `Completed (n)`, so a new
  order is noticeable even when it lands on a later page.
- **Live indicator:** under the clock, "Live" (green) means updates are
  arriving; "Reconnecting…" or "Could not refresh orders" (red) means the
  screen may be behind. The browser reconnects on its own and the page reloads
  tickets on reconnect.
- **Safety nets:** the page also reloads every 30 seconds and whenever the
  screen becomes visible again. The server sends a keep-alive every 25 seconds
  so proxies such as Render's don't close idle connections.

The stream requires sign-in like the other `/api/kitchen/` routes. Connected
screens are tracked in the server's memory, which suits the current single
Render instance; running several instances would need a shared channel such as
Postgres `LISTEN/NOTIFY`. To inspect the stream with curl, send
`Accept: text/event-stream` (browsers do this automatically).

Manual verification (places real orders on the shared database):

1. Open `/kitchen.html` and confirm the indicator under the clock reads "Live".
2. Place a Cashier order in another window. Without reloading, the ticket
   appears within a second or two with a NEW badge and rose ring, and the
   Active count goes up. Repeat from the Customer Kiosk.
3. Tap the NEW ticket (not its button): the highlight clears. Untapped, it
   clears after about a minute.
4. With two kitchen tabs open, complete an order in one; the other moves it to
   Completed on its own.
5. Stop the server: the indicator turns red. Start it again: it returns to
   "Live" and any orders placed meanwhile appear.
6. While signed out, `GET /api/kitchen/stream` must return 401.

## Kitchen Display: drink recipes (SCRUM-94)

Each drink on a ticket is a card showing its name, sweetness, ice, and extra
toppings. Tapping it opens a pop-up with numbered steps for making that drink
with exactly those customizations. Steps that come from the order (sweetness,
ice, extra toppings) are highlighted. Close the pop-up with **Close**, Esc, or
by tapping outside it. Live refreshes don't close it. Tapping a drink card on a
NEW ticket also clears its NEW highlight.

Recipes are in `src/main/resources/public/kitchen-recipes.js`, a plain
JavaScript file (`*.json` is gitignored). Every drink on the menu as of
2026-11-11 has a written recipe for the standard 24 oz cup:

- **Recipe fields:** `method` (`shaken`, `layered` for fresh milk drinks, or
  `blended`), plus `prep`, `cup` (bottom of the cup), `base` (shaker, blender,
  or poured over ice), `top`, and `note`. Don't list sweetness, ice, or extra
  toppings; they are added from the order.
- **Sweetness** is sugar syrup: 30% 0.5 oz, 50% 0.75 oz, 80% 1.25 oz,
  100% 1.5 oz, 0% none. Honey and condensed milk in a recipe are unchanged.
- **Ice:** shaken drinks use a full scoop (Regular) or half scoop (Less) in the
  shaker; layered drinks fill the cup or half the cup; blended drinks use 1.5 or
  1 cup. No Ice tops the drink off with extra of its main liquid.
- **Extra toppings** (boba, popping boba, jellies, pudding, and ice cream) go
  into the bottom of the cup first, before the drink. Only Crema goes on top.
- **Matching:** recipes are matched by the drink's menu name, ignoring case.
  Renaming a drink in the Manager Dashboard means renaming its entry too.
- **New drinks:** a drink with no entry gets standard steps built from its
  linked ingredients and category, and the pop-up says no written recipe exists
  yet. Add an entry to replace them.

### Seasonal drink data to fix (Manager Dashboard)

The Seasonal recipes follow the drink names, but their linked ingredients don't
match, so inventory deduction for them is incomplete:

| Drink | Linked now | Missing from links | Not in inventory |
|---|---|---|---|
| Strawberry Banana Blast | nothing | Strawberry Puree, Whole Milk, packaging | banana |
| Pumpkin Spice Milk Tea | nothing | Black Tea, Whole Milk, packaging | pumpkin spice syrup, cinnamon |
| Pumpkin Spice Matcha | Black Tea (not in the drink) | Matcha Powder, Whole Milk, packaging | pumpkin spice syrup |
| Midnight Poison Tea | Black Tea, Oreo Crumbs, Honey, Sugar Syrup, Blackberry Syrup | packaging (Cup, Sealing Film, Boba Straw, Napkin) | none |
| Peppermint Mocha Milk Tea | Black Tea, Coffee, Whole Milk, Ice, packaging | Napkin | mocha sauce, peppermint syrup |

Manual verification (read-only; no database writes):

1. Open `/kitchen.html` with an active order and tap a drink card. The pop-up
   shows the order number, the drink, its customizations, and numbered steps.
2. Check that sweetness, ice, and each extra topping appear as highlighted
   steps, for example 0% (no sugar syrup), No Ice (top off), Ice Cream or a
   jelly (bottom of the cup, before the drink), and Crema (on top).
3. Close with the button, Esc, and a tap outside. Leave it open while a new
   order arrives; it stays open.
4. Check the pop-up on a touch screen at kitchen-screen width and on a narrow
   window (steps scroll inside the pop-up).

## Configuration

### Weather caching (SCRUM-128)

`GET /weather` reuses successful NWS observations for 10 minutes in server
memory. The station lookup is cached for 24 hours per configured location.
Concurrent requests share one refresh. After a provider or response
validation failure, requests receive the existing weather-unavailable response
for a 30-second cooldown before another provider call is allowed. Expired data
is not shown as current weather. Interrupted requests retain the existing 503
behavior and are not cached.

The cache is separate for each server process and clears on restart. A change
to the configured restaurant coordinates invalidates the previous cached result
on the next request; invalid coordinates still fail validation. Environment
configuration changes normally require restarting the app.

Repeated requests to `/weather` within 10 minutes should reuse the result;
after expiry, the next request refreshes it. This endpoint does not access or
modify the database. The kiosk weather box and recommendations share the same
cached server response without frontend changes.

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

Requires Java 25 LTS and Maven. From the `web` directory, build and run:

```powershell
mvn package
java -jar .\target\app.jar
```

The app automatically reads `.env` when launched from the `web` directory.
Open http://localhost:7070.

## Deploy on Render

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

## Loyalty program (SCRUM-91)

Customers sign in on the Customer Kiosk with **Sign in with Google** in the
Rewards card at the top of the cart. There is no separate loyalty login: the
account is keyed by the customer's lowercased Google email, so signing in
again always loads the same points (SCRUM-159). Customer sign-in skips the
staff `ALLOWED_EMAILS` check. It sets only `customerEmail` in the session,
never `userEmail`, so it grants no access to staff pages. The cart is kept in
`sessionStorage` while the customer is away at Google and restored on return.

Rules (SCRUM-160, SCRUM-161, SCRUM-162), all in `Loyalty.java`:

- **Earning:** 10 points per $1 of the subtotal after rewards, before tax and
  tip, times the tier multiplier, rounded down. Kiosk orders only.
- **Redeeming:** 500 points for a free drink. The most expensive drink's base
  price becomes $0 (toppings are still charged). That sale is saved with
  `drink_price = 0`, so sales reports stay accurate. Tax and tip percentages
  apply to the discounted subtotal. One reward per order.
- **Tiers:** set by lifetime points, which never go down when points are spent.

| Tier | Lifetime points | Earns |
|---|---|---|
| Apprentice | 0 | 1× |
| Enchanter | 1,000 | 1.1× |
| Sorcerer | 2,500 | 1.25× |
| Archmage | 5,000 | 1.5× |

The Rewards card shows the balance, tier, progress toward the next free drink
and the next tier, and a **How rewards work** section. At checkout, a customer
with enough points sees a **Use 500 points for a free drink** toggle and a
preview of the points the order will earn; signed-out customers see a sign-in
link. The confirmation screen shows points earned and the new balance. The
customer is signed out of rewards when the kiosk starts a new order.

Points are spent and earned inside the checkout transaction. The account row
is locked (`SELECT ... FOR UPDATE`) first, so the same points can't be redeemed
twice by concurrent checkouts; a failed checkout changes no points. Each order
records `loyalty_email`, `points_earned`, and `points_redeemed`.

### Database migration

Run `sql_scripts/add_loyalty.sql` once before deploying. It creates
`loyalty_account` and adds the three loyalty columns to `orders`. Orders from
customers who aren't signed in don't touch the new columns. Like `orders`, this
table is not in `tables.sql`.

### Manual verification

These checks write orders, stock, and points; use an approved database.

1. On the kiosk, add a drink, then **Sign in with Google** with any Google
   account. You return to the kiosk signed in, with the cart intact, 0 points
   and the Apprentice tier.
2. Place an order. The confirmation shows points earned (10 per $1 of the
   subtotal). Start a new order: the kiosk signs you out. Sign in again and the
   balance is still there.
3. With at least 500 points (for testing, `UPDATE loyalty_account SET points = 500`),
   turn on the free drink toggle. The review shows the reward, tax drops
   accordingly, and after ordering the balance falls by 500 (plus points earned).
4. Open two kiosk tabs with exactly 500 points and redeem in both. Only one
   order succeeds; the other shows "You don't have enough points".
5. Signed in as a customer only, `/cashier.html` still redirects to sign-in.

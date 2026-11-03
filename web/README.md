# Boba Shop POS — Web App (Project 3)

One Java (Javalin) server that serves every view and the JSON API.

| URL | View |
|---|---|
| `/` | Portal Hub |
| `/cashier.html` | Cashier Screen (working) |
| `/kiosk.html` | Customer Kiosk (placeholder) |
| `/manager.html` | Manager Dashboard (placeholder) |
| `/kitchen.html` | Kitchen Display (placeholder) |
| `/login.html` | Google sign-in (SCRUM-18) |

API routes (in `src/main/java/Server.java`):

| Route | Returns |
|---|---|
| `GET /api/health` | `{"status":"ok"}` |
| `GET /api/menu` | drinks |
| `GET /api/options` | sweetness, ice levels, toppings, employees |
| `POST /api/orders` | saves an order, returns `{"orderId": n}` |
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

## Configuration

The app reads `DB_URL`, `DB_USER`, `DB_PASSWORD`, `GOOGLE_CLIENT_ID`,
`GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI`, `ALLOWED_EMAILS`, and
optionally `PORT` from the process environment. For local development, it
also reads these values from `web/.env`; real environment variables take
precedence. Keep `.env` private and do not commit it. Values may be
unquoted or wrapped in matching single or double quotes. `PORT` defaults to
7070 locally and is set automatically by Render.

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

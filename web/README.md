# Boba Shop POS — Web App (Project 3)

One Java (Javalin) server that serves every view and the JSON API.

| URL | View |
|---|---|
| `/` | Portal Hub |
| `/cashier.html` | Cashier Screen (working) |
| `/kiosk.html` | Customer Kiosk (placeholder) |
| `/manager.html` | Manager Dashboard (placeholder) |
| `/kitchen.html` | Kitchen Display (placeholder) |

API routes (in `src/main/java/Server.java`):

| Route | Returns |
|---|---|
| `GET /api/health` | `{"status":"ok"}` |
| `GET /api/menu` | drinks |
| `GET /api/options` | sweetness, ice levels, toppings, employees |
| `POST /api/orders` | saves an order, returns `{"orderId": n}` |

`src/main/java/database.java` is the same query code from the JavaFX app.
The only change is that the connection URL now comes from `DB_URL`.

## Environment variables

| Name | Example |
|---|---|
| `DB_URL` | `jdbc:postgresql://csce-315-db.engr.tamu.edu/squad_31_db` |
| `DB_USER` | your team database user |
| `DB_PASSWORD` | your team database password |
| `PORT` | set automatically by Render (defaults to 7070 locally) |

## Run locally

Requires Java 21 and Maven.

```bash
cd web
mvn package
DB_URL=jdbc:postgresql://csce-315-db.engr.tamu.edu/squad_31_db DB_USER=... DB_PASSWORD=... java -jar target/app.jar
```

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
   open `https://<service-name>.onrender.com`. That is the live portal link.

Every push to `main` redeploys automatically.

Free services sleep after ~15 minutes idle; the first request afterwards takes
30–60 seconds. Open the site shortly before a demo.

## Adding a view

1. Add the page in `src/main/resources/public/` (copy `kiosk.html` as a start).
2. Add any routes it needs in `Server.java`, calling methods in `database.java`.
3. Link it from `index.html` if it isn't already.

# project3-team31

CSCE 331 Project 3: point-of-sale database for a bubble tea shop (Team 31).

Render Hosted App Link: https://project3-team31.onrender.com/

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [System Architecture](#system-architecture)
- [Repository Structure](#repository-structure)
- [Seeding the Database](#seeding-the-database)
- [Sales Data](#sales-data)
- [Database Schema](#database-schema)
- [Team Contributions](#team-contributions)

## Features

### Point-of-Sale
- **Order Processing:** Create and process transactions with automatic price calculations.
- **Drink Customization:** Select drinks with customizable sweetness levels, ice levels, and optional toppings.
- **Transaction History:** Store and retrieve past orders, including timestamps, employee information, and pricing.

### Inventory & Menu Management
- **Inventory Tracking:** Monitor ingredient and supply quantities across menu items.
- **Low-Stock Monitoring:** Identify items below minimum stock thresholds to support restocking.
- **Menu Management:** Manage drink categories, prices, toppings, and ingredient associations.

### Sales Analytics
- **Sales Reporting:** Analyze revenue, transaction volume, and popular menu items through SQL queries.
- **Historical Data:** Maintain transaction records with original purchase prices for accurate reporting.

### Database & Data Generation
- **PostgreSQL Integration:** Relational database with primary and foreign keys to maintain data integrity.
- **Synthetic Sales Data:** Generate 52 weeks of realistic transactions reflecting rush hours, seasonal trends, and peak business days.
- **Automated Seeding:** Populate database tables using Python-generated CSV files and SQL scripts.

## Tech Stack

| Technology | Purpose |
|---|---|
| **JavaFX** | Frontend framework for building the graphical user interface (GUI). |
| **FXML** | Defines UI components, buttons, and screen layouts. |
| **JavaFX CSS** | Styles UI elements, including colors, fonts, and visual appearance. |
| **Java** | Handles application logic, user interactions, input validation, and features. |
| **JDBC (PostgreSQL Driver)** | Enables communication between Java and PostgreSQL. |
| **PostgreSQL** | Relational database for storing and managing application data. |
| **Python** | Generates CSV files used to populate database tables. |

## System Architecture

The application follows a layered architecture: **JavaFX / FXML → Java controllers → JDBC / SQL → PostgreSQL**.

<details>
<summary><strong>View architecture layers, data flow, and initialization</strong></summary>

### Architecture Layers

**1. Presentation Layer — JavaFX / FXML**
- Displays the application's graphical interface.
- Provides interactive components such as buttons, tables, forms, and menus.
- Captures user input and displays application results.

**2. Application Layer — Java**
- Handles user events through JavaFX controller classes.
- Implements business logic, such as order processing and data validation.
- Coordinates interactions between the interface and database.
- Executes database operations using JDBC.

**3. Data Access Layer — JDBC / SQL**
- Establishes connections to PostgreSQL.
- Executes SQL queries and updates.
- Converts database results into data usable by the application.

**4. Database Layer — PostgreSQL**
- Stores application data in relational tables.
- Maintains relationships through primary and foreign keys.
- Supports CRUD (Create, Read, Update, Delete) operations.
- Provides persistent storage for transactions, inventory, and menu information.

### Data Flow

1. A user interacts with the JavaFX graphical interface.
2. The interface triggers an event handled by a Java controller.
3. Java processes the request and executes the required business logic.
4. JDBC sends SQL statements to PostgreSQL.
5. PostgreSQL processes the request and returns results.
6. Java processes the response and updates the GUI.

### Data Initialization

Python scripts generate structured CSV datasets for database initialization and testing, including menu items, inventory records, and simulated sales transactions.

The generated data is imported into PostgreSQL and accessed by the Java application through SQL queries.

</details>

## Repository Structure

| Directory | Purpose |
|---|---|
| `csv_scripts/` | Python scripts that generate the seed CSVs |
| `data/` | Generated CSV files loaded into the database |
| `sql_scripts/` | Schema/seed script |
| `SQL Queries/` | SQL queries for verifying the database |

## Seeding the Database

<details>
<summary><strong>View database seeding instructions</strong></summary>

1. Generate the CSVs from inside `csv_scripts`. Order matters, because `drink_ingredient.py` and `sales_history.py` read CSVs made by earlier scripts:

   ```bash
   python3 inventory.py
   python3 drink.py
   python3 topping.py
   python3 sweetness.py
   python3 ice_level.py
   python3 employees.py
   python3 customers.py
   python3 drink_ingredient.py
   python3 sales_history.py
   ```

2. From the repo root, run the seed script. It drops and recreates every table, loads each CSV with `\copy`, and resets the ID sequences:

   ```bash
   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/tables.sql
   ```

</details>

## Sales Data

`sales_history.py` generates 52 weeks of sales (Oct 1, 2025 to Sep 30, 2026) totaling about $1M. It uses a fixed random seed, so the data is the same every run.

<details>
<summary><strong>View sales-generation assumptions</strong></summary>

- **Peak days:** Nov 15, 2025 (Texas A&M vs. South Carolina game), Jan 12, 2026 (first day of Spring), Aug 24, 2026 (first day of Fall)
- **Slow periods:** Winter break, spring break, and summer
- **Daily pattern:** Open 11 AM to 11 PM, with lunch (12 to 2 PM) and evening (5 to 7 PM) rushes
- **Prices:** Each sale stores the drink and topping price at the time of purchase

</details>

## Database Schema

```mermaid
erDiagram
    inventory ||--o{ drink_ingredient : "used in"
    drink ||--o{ drink_ingredient : "made with"
    inventory ||--o{ topping : "stocks"
    inventory |o--o{ sweetness : "sugar syrup"
    inventory |o--o{ ice_level : "ice"
    employees ||--o{ sales_history : "rings up"
    customers |o--o{ sales_history : "places"
    drink ||--o{ sales_history : "sold in"
    topping |o--o{ sales_history : "added to"
    sweetness ||--o{ sales_history : ""
    ice_level ||--o{ sales_history : ""
```

<details>
<summary><strong>View detailed table definitions</strong></summary>

### `inventory`
Ingredients and single-use supplies. `stock` is counted in servings.

| Column | Type | Notes |
|---|---|---|
| item_id | SERIAL | Primary key |
| name | TEXT | Unique |
| stock | INT | Servings remaining, must be ≥ 0 |
| min_stock | INT | Minimum to keep on hand; items below it appear in the restock report |

### `drink`
Menu items.

| Column | Type | Notes |
|---|---|---|
| drink_id | SERIAL | Primary key |
| name | TEXT | Unique |
| category | TEXT | Milk Tea, Fruit Tea, Matcha Tea, or Blended |
| price | NUMERIC(5,2) | Current menu price |

### `drink_ingredient`
Links each drink to the inventory items it uses, including cups, sealing film, straws, and napkins.

| Column | Type | Notes |
|---|---|---|
| drink_id | INT | References `drink`; part of primary key |
| item_id | INT | References `inventory`; part of primary key |

### `topping`

| Column | Type | Notes |
|---|---|---|
| topping_id | SERIAL | Primary key |
| item_id | INT | References `inventory` |
| name | TEXT | Unique |
| price | NUMERIC(5,2) | Current price |

### `sweetness`

| Column | Type | Notes |
|---|---|---|
| sweetness_id | SERIAL | Primary key |
| item_id | INT | References Sugar Syrup in `inventory`; NULL for 0% |
| percent | INT | 0, 30, 50, 80, or 100 |

### `ice_level`

| Column | Type | Notes |
|---|---|---|
| ice_level_id | SERIAL | Primary key |
| item_id | INT | References Ice in `inventory`; NULL for No Ice |
| name | TEXT | No Ice, Less, or Regular |

### `employees`

| Column | Type | Notes |
|---|---|---|
| employee_id | SERIAL | Primary key |
| name | TEXT | |
| position | TEXT | Owner, Manager, or Cashier |

### `customers`

| Column | Type | Notes |
|---|---|---|
| cus_id | SERIAL | Primary key |
| cus_lname | TEXT | |
| cus_fname | TEXT | |

### `sales_history`
One row per order. Each order is one drink with an optional topping.

| Column | Type | Notes |
|---|---|---|
| sale_id | SERIAL | Primary key |
| employee_id | INT | References `employees` |
| customer_id | INT | References `customers`; NULL for walk-ins |
| sale_date | TIMESTAMP | Indexed |
| drink_id | INT | References `drink` |
| ice_level_id | INT | References `ice_level` |
| sweetness_id | INT | References `sweetness` |
| topping_id | INT | References `topping`; NULL for no topping |
| drink_price | NUMERIC(5,2) | Drink price at time of sale |
| topping_price | NUMERIC(5,2) | Topping price at time of sale; defaults to 0 |
| tip_amount | NUMERIC(5,2) | Defaults to 0 |
| total_price | NUMERIC(6,2) | Generated: `drink_price + topping_price` (excludes tip) |

</details>

## Team Contributions

| Team Member | Contributions |
|---|---|
| Denise Zonoz | `drink.py`, `topping.py`, `sweetness.py`, `ice_level.py`, `customers.py` |
| Elisa Bibb | `tables.sql`, `inventory.py`, `drink_ingredient.py` |
| Andy Chen | `generate_sales.py`, `sales_history.py` |
| Will Wittman | `employees.py`, SQL queries |
| Alan Conde | SQL queries |

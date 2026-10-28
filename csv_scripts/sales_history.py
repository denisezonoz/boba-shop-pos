import csv
import random
from datetime import datetime, date, time, timedelta
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

START_DATE = date(2025, 10, 1)
END_DATE = date(2026, 9, 30)
TARGET_REVENUE = 1100000

# Peak days have significantly higher traffic than a normal day
PEAK_DAYS = {
    date(2025, 11, 15): 3.0,  # Texas A&M vs. South Carolina football game
    date(2026, 1, 12): 2.0,   # First day of Spring 2026
    date(2026, 8, 24): 2.5,   # First day of Fall 2026
}

# Keeps the generated data consistent each time the script is run
random.seed(31)


def load_csv(csv_path):
    with open(csv_path, newline="") as f:
        return list(csv.DictReader(f))


def daily_weight(current_date):
    weight = 1.0
    weekday = current_date.weekday()

    # Fridays and Saturdays are busier, while Sundays are slightly slower
    if weekday == 4:
        weight *= 1.15
    elif weekday == 5:
        weight *= 1.10
    elif weekday == 6:
        weight *= 0.90

    # Reduce traffic when fewer students are in College Station
    if date(2025, 12, 20) <= current_date <= date(2026, 1, 11):
        weight *= 0.55

    if date(2026, 3, 9) <= current_date <= date(2026, 3, 13):
        weight *= 0.55

    if date(2026, 5, 10) <= current_date <= date(2026, 8, 23):
        weight *= 0.70

    if current_date in PEAK_DAYS:
        weight *= PEAK_DAYS[current_date]

    # Add natural day-to-day variation
    weight *= random.uniform(0.90, 1.10)

    return weight


def random_sale_time(current_date):
    # Store is open from 11 AM through 11 PM every day
    hours = list(range(11, 23))
    hour_weights = []

    for hour in hours:
        weight = 1.0

        # Lunch and evening rush hours have more orders
        if 12 <= hour < 14:
            weight = 2.2
        elif 17 <= hour < 19:
            weight = 2.0
        elif 14 <= hour < 17:
            weight = 1.3

        hour_weights.append(weight)

    hour = random.choices(hours, weights=hour_weights, k=1)[0]
    minute = random.randint(0, 59)
    second = random.randint(0, 59)

    return datetime.combine(current_date, time(hour, minute, second))


def main():
    drinks = load_csv(DATA_DIR / "drink.csv")
    toppings = load_csv(DATA_DIR / "topping.csv")
    employees = load_csv(DATA_DIR / "employees.csv")
    customers = load_csv(DATA_DIR / "customers.csv")
    sweetness = load_csv(DATA_DIR / "sweetness.csv")
    ice_levels = load_csv(DATA_DIR / "ice_level.csv")

    # Give common menu items a higher chance of being ordered
    drink_weights = []

    for drink in drinks:
        if drink["name"] in [
            "Classic Pearl Milk Tea",
            "Honey Pearl Milk Tea",
            "Taro Pearl Milk Tea",
            "Matcha Pearl Milk Tea",
        ]:
            drink_weights.append(10)
        elif drink["name"] in [
            "Mango Green Tea",
            "Thai Tea w/ Pearl",
            "Oreo w/ Pearl",
            "Strawberry Matcha Fresh Milk",
        ]:
            drink_weights.append(7)
        else:
            drink_weights.append(4)

    # Estimate the number of transactions needed for approximately $1 million
    average_drink_price = sum(
        float(row["price"]) * weight
        for row, weight in zip(drinks, drink_weights)
    ) / sum(drink_weights)

    average_topping_price = (
        sum(float(row["price"]) for row in toppings) / len(toppings)
    )

    average_sale_price = average_drink_price + 0.35 * average_topping_price
    total_sales = round(TARGET_REVENUE / average_sale_price)

    # Assign traffic weights to every day in the 52-week period
    dates = []
    weights = []

    current_date = START_DATE

    while current_date <= END_DATE:
        dates.append(current_date)
        weights.append(daily_weight(current_date))
        current_date += timedelta(days=1)

    total_weight = sum(weights)

    daily_sales = [
        round(total_sales * weight / total_weight)
        for weight in weights
    ]

    out_path = DATA_DIR / "sales_history.csv"
    total_revenue = 0
    sale_id = 1

    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow([
            "sale_id",
            "employee_id",
            "cus_id",
            "sale_date",
            "drink_id",
            "ice_level_id",
            "sweetness_id",
            "topping_id",
            "drink_price",
            "topping_price",
            "tip_amount",
        ])

        for current_date, sales_count in zip(dates, daily_sales):

            # Generate and sort all transaction times for the day
            sale_times = [
                random_sale_time(current_date)
                for _ in range(sales_count)
            ]
            sale_times.sort()

            for sale_date in sale_times:

                # Drink choice follows the menu popularity weights
                drink = random.choices(
                    drinks,
                    weights=drink_weights,
                    k=1
                )[0]

                # About 35% of sales include a topping
                if random.random() < 0.35:
                    topping = random.choice(toppings)
                    topping_id = topping["topping_id"]
                    topping_price = float(topping["price"])
                else:
                    topping_id = ""
                    topping_price = 0.00

                # About 30% of sales are associated with a registered customer
                if random.random() < 0.30:
                    cus_id = random.choice(customers)["cus_id"]
                else:
                    cus_id = ""

                employee_id = random.choice(employees)["employee_id"]
                sweetness_id = random.choice(sweetness)["sweetness_id"]
                ice_level_id = random.choice(ice_levels)["ice_level_id"]

                drink_price = float(drink["price"])

                # Most customers do not tip, with smaller tips being more common
                tip_amount = random.choices(
                    [0.00, 1.00, 2.00, 3.00, 5.00],
                    weights=[60, 15, 15, 7, 3],
                    k=1
                )[0]

                writer.writerow([
                    sale_id,
                    employee_id,
                    cus_id,
                    sale_date.strftime("%Y-%m-%d %H:%M:%S"),
                    drink["drink_id"],
                    ice_level_id,
                    sweetness_id,
                    topping_id,
                    f"{drink_price:.2f}",
                    f"{topping_price:.2f}",
                    f"{tip_amount:.2f}",
                ])

                total_revenue += drink_price + topping_price
                sale_id += 1

    print(f"Created {sale_id - 1} sales")
    print(f"Average sales per day: {(sale_id - 1) / len(dates):.1f}")
    print(f"Total revenue: ${total_revenue:,.2f}")


if __name__ == "__main__":
    main()
import random
import psycopg2
from datetime import datetime, timedelta

conn = psycopg2.connect(
    host="csce-315-db.engr.tamu.edu",
    database="squad_31_db",
    user="squad_31",
    password=""
)

cur = conn.cursor()

# IDs from existing tables
employees = [1, 2, 3, 4, 5]
drinks = list(range(1, 27))
sweetness = [1, 2, 3, 4, 5]
ice_levels = [1, 2, 3]
toppings = [None] + list(range(1, 11))

# Popularity weights
employee_weights = [2, 5, 10, 10, 10]

drink_weights = [
    10, 9, 7, 5, 8, 8, 6, 5, 7,
    8, 5, 6, 5,
    7, 6, 5, 5, 4,
    6, 5, 5, 4, 5, 3, 4, 3
]

sweetness_weights = [5, 15, 35, 30, 15]
ice_weights = [10, 30, 60]

# None is most common; pearls are most popular topping
topping_weights = [40, 20, 6, 6, 5, 5, 7, 3, 3, 2, 3]


def generate_time(day):

    # Saturday/Sunday
    if day.weekday() >= 5:
        hours = list(range(9, 21))
    else:
        hours = list(range(7, 22))

    # Rush hours: 12-2 PM and 5-7 PM
    weights = []

    for hour in hours:
        if 12 <= hour < 14:
            weights.append(4)
        elif 17 <= hour < 19:
            weights.append(5)
        else:
            weights.append(1)

    hour = random.choices(hours, weights=weights)[0]

    return datetime(
        day.year,
        day.month,
        day.day,
        hour,
        random.randint(0, 59),
        random.randint(0, 59)
    )


current_day = datetime(2025, 9, 25)
sales_created = 0

# TEST: only generate 1000 sales for now
while sales_created < 1000:

    daily_sales = 5

    # Generate all times first
    sale_times = []

    for _ in range(daily_sales):
        sale_times.append(generate_time(current_day))

    # Sort earliest -> latest
    sale_times.sort()

    # Generate each sale in chronological order
    for date in sale_times:

        employee_id = random.choices(
            employees, weights=employee_weights
        )[0]

        drink_id = random.choices(
            drinks, weights=drink_weights
        )[0]

        sweetness_id = random.choices(
            sweetness, weights=sweetness_weights
        )[0]

        ice_level_id = random.choices(
            ice_levels, weights=ice_weights
        )[0]

        topping_id = random.choices(
            toppings, weights=topping_weights
        )[0]

        tip = random.choices(
            [0, 1, 2, 3, 5],
            weights=[35, 25, 25, 10, 5]
        )[0]

        cur.execute("""
            INSERT INTO salesHistory
            (employee_id, drink_id, sweetness_id,
             topping_id, ice_level_id, tip, date)
            VALUES (%s, %s, %s, %s, %s, %s, %s)
        """, (
            employee_id,
            drink_id,
            sweetness_id,
            topping_id,
            ice_level_id,
            tip,
            date
        ))

        sales_created += 1

    current_day += timedelta(days=1)

conn.commit()
cur.close()
conn.close()

print("Generated 1000 sales.")
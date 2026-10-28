import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# (name, category, price)
# Prices are strings so they keep two decimals ("5.50", not "5.5")

# drink_id is assigned by position (1-indexed) below - generate_sales.py and
# drink_ingredient.csv reference these ids, so don't reorder rows without updating them.
DRINKS = [
    ("Classic Pearl Milk Tea", "Milk Tea", "5.50"),
    ("Honey Pearl Milk Tea", "Milk Tea", "5.75"),
    ("Coffee Creama", "Milk Tea", "6.00"),
    ("Coffee Milk Tea w/ Coffee Jelly", "Milk Tea", "6.00"),
    ("Hokkaido Pearl Milk Tea", "Milk Tea", "6.00"),
    ("Taro Pearl Milk Tea", "Milk Tea", "6.00"),
    ("Mango Green Milk Tea", "Milk Tea", "5.75"),
    ("Golden Retriever", "Milk Tea", "6.25"),
    ("Coconut Pearl Milk Tea", "Milk Tea", "5.75"),
    ("Mango Green Tea", "Fruit Tea", "5.25"),
    ("Passion Chess", "Fruit Tea", "5.75"),
    ("Berry Lychee Burst", "Fruit Tea", "6.00"),
    ("Honey Lemonade", "Fruit Tea", "5.00"),
    ("Matcha Pearl Milk Tea", "Matcha Tea", "6.25"),
    ("Matcha Fresh Milk", "Matcha Tea", "6.00"),
    ("Strawberry Matcha Fresh Milk", "Matcha Tea", "6.75"),
    ("Mango Matcha Fresh Milk", "Matcha Tea", "6.75"),
    ("Matcha Ice Blended", "Matcha Tea", "6.50"),
    ("Oreo w/ Pearl", "Blended", "6.50"),
    ("Taro w/ Pudding", "Blended", "6.50"),
    ("Thai Tea w/ Pearl", "Blended", "6.25"),
    ("Coffee w/ Ice Cream", "Blended", "6.75"),
    ("Mango w/ Ice Cream", "Blended", "6.75"),
    ("Strawberry w/ Lychee Jelly & Ice Cream", "Blended", "7.00"),
    ("Peach Tea w/ Lychee Jelly", "Blended", "6.25"),
    ("Lava Flow", "Blended", "7.00"),
]


# Main writes all the data from DRINKS, with an added drink_id, to data/drink.csv
def main():
    out_path = DATA_DIR / "drink.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["drink_id", "name", "category", "price"])
        for drink_id, (name, category, price) in enumerate(DRINKS, start=1):
            writer.writerow([drink_id, name, category, price])


if __name__ == "__main__":
    main()
import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# (item_id, name, price)
# item_id is the topping's row in inventory.py (Pearls is the 23rd row)
# Prices are strings so they keep two decimals ("1.00", not "1.0")

# topping_id is assigned by position (1-indexed) below - generate_sales.py
# references these ids, so don't reorder rows without updating it.
TOPPINGS = [
    (23, "Pearls (boba)", "0.75"),
    (24, "Lychee Jelly", "0.75"),
    (25, "Coffee Jelly", "0.75"),
    (26, "Crystal Boba", "0.75"),
    (27, "Honey Jelly", "0.75"),
    (28, "Pudding", "0.75"),
    (29, "Mango Popping Boba", "0.85"),
    (30, "Strawberry Popping Boba", "0.85"),
    (31, "Ice Cream", "1.25"),
    (32, "Crema", "1.00"),
]


# Main writes all the data from TOPPINGS, with an added topping_id, to data/topping.csv
def main():
    out_path = DATA_DIR / "topping.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["topping_id", "item_id", "name", "price"])
        for topping_id, (item_id, name, price) in enumerate(TOPPINGS, start=1):
            writer.writerow([topping_id, item_id, name, price])


if __name__ == "__main__":
    main()
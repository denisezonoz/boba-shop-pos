import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# (name, stock, min_stock)
# min_stock is the amount to keep on hand; the restock report lists items below it
# Stock is counted by serving size - if we have 300 "Pearls", we can make 300 drinks with Pearls
# Later when we make UI, determine how much we reorder when an ingredient runs out

# item_id is assigned by position (1-indexed) below, not stored explicitly - topping.csv,
# sweetness.csv, ice_level.csv, and drink_ingredient.csv all hardcode/reference these ids,
# so don't reorder, insert, or delete rows here without regenerating those files.
INVENTORY = [
    ("Black Tea", 420, 100),
    ("Green Tea", 380, 100),
    ("Oolong Tea", 150, 50),
    ("Thai Tea", 120, 50),
    ("Coffee", 200, 60),
    ("Whole Milk", 300, 80),
    ("Non-Dairy Creamer", 500, 120),
    ("Condensed Milk", 90, 30),
    ("Matcha Powder", 260, 70),
    ("Taro Powder", 180, 50),
    ("Oreo Crumbs", 70, 75),
    ("Honey", 160, 40),
    ("Hokkaido Syrup", 110, 30),
    ("Sugar Syrup", 900, 200),
    ("Mango Puree", 210, 60),
    ("Strawberry Puree", 170, 50),
    ("Passion Fruit Puree", 95, 30),
    ("Lychee Syrup", 85, 30),
    ("Peach Syrup", 75, 30),
    ("Pineapple Puree", 12, 30),
    ("Coconut Milk", 100, 30),
    ("Lemon Juice", 80, 25),
    ("Pearls", 450, 150),
    ("Lychee Jelly", 140, 40),
    ("Coffee Jelly", 90, 30),
    ("Crystal Boba", 110, 30),
    ("Honey Jelly", 8, 30),
    ("Pudding", 130, 40),
    ("Mango Popping Boba", 60, 20),
    ("Strawberry Popping Boba", 55, 20),
    ("Ice Cream", 150, 40),
    ("Crema", 100, 30),
    ("Ice", 1500, 400),
    ("Cup", 1800, 500),
    ("Sealing Film", 1600, 500),
    ("Boba Straw", 2000, 500),
    ("Napkin", 4000, 1000),
]


# Main writes all the data from INVENTORY, with an added item_id, to data/inventory.csv
def main():
    out_path = DATA_DIR / "inventory.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["item_id", "name", "stock", "min_stock"])
        for item_id, (name, stock, min_stock) in enumerate(INVENTORY, start=1):
            writer.writerow([item_id, name, stock, min_stock])


if __name__ == "__main__":
    main()

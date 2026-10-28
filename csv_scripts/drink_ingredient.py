import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# Names must exactly match data/drink.csv and data/inventory.csv - 
# run inventory.py first, since drink_id/item_id are looked up from those files.

# drink name -> ordered list of inventory item names it requires
# (Recipes are just estimated)
RECIPES = {
    "Classic Pearl Milk Tea": [
        "Black Tea", "Non-Dairy Creamer", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Honey Pearl Milk Tea": [
        "Black Tea", "Non-Dairy Creamer", "Honey", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Coffee Creama": [
        "Black Tea", "Coffee", "Non-Dairy Creamer", "Crema",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Coffee Milk Tea w/ Coffee Jelly": [
        "Black Tea", "Coffee", "Non-Dairy Creamer", "Coffee Jelly",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Hokkaido Pearl Milk Tea": [
        "Black Tea", "Non-Dairy Creamer", "Hokkaido Syrup", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Taro Pearl Milk Tea": [
        "Taro Powder", "Whole Milk", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Mango Green Milk Tea": [
        "Green Tea", "Non-Dairy Creamer", "Mango Puree",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Golden Retriever": [
        "Thai Tea", "Whole Milk", "Condensed Milk", "Hokkaido Syrup", "Pudding",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Coconut Pearl Milk Tea": [
        "Black Tea", "Non-Dairy Creamer", "Coconut Milk", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Mango Green Tea": [
        "Green Tea", "Mango Puree",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Passion Chess": [
        "Green Tea", "Passion Fruit Puree", "Lychee Jelly",
        "Crystal Boba", "Mango Popping Boba",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Berry Lychee Burst": [
        "Green Tea", "Strawberry Puree", "Lychee Syrup", "Strawberry Popping Boba",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Honey Lemonade": [
        "Lemon Juice", "Honey", "Honey Jelly",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Matcha Pearl Milk Tea": [
        "Matcha Powder", "Non-Dairy Creamer", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Matcha Fresh Milk": [
        "Matcha Powder", "Whole Milk",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Strawberry Matcha Fresh Milk": [
        "Matcha Powder", "Whole Milk", "Strawberry Puree",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Mango Matcha Fresh Milk": [
        "Matcha Powder", "Whole Milk", "Mango Puree",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Matcha Ice Blended": [
        "Matcha Powder", "Whole Milk",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Oreo w/ Pearl": [
        "Oreo Crumbs", "Whole Milk", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Taro w/ Pudding": [
        "Taro Powder", "Whole Milk", "Pudding",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Thai Tea w/ Pearl": [
        "Thai Tea", "Condensed Milk", "Pearls",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Coffee w/ Ice Cream": [
        "Coffee", "Whole Milk", "Ice Cream",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Mango w/ Ice Cream": [
        "Mango Puree", "Ice Cream",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Strawberry w/ Lychee Jelly & Ice Cream": [
        "Strawberry Puree", "Lychee Jelly", "Ice Cream",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Peach Tea w/ Lychee Jelly": [
        "Oolong Tea", "Peach Syrup", "Lychee Jelly",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
    "Lava Flow": [
        "Thai Tea", "Whole Milk", "Hokkaido Syrup",
        "Strawberry Puree", "Pineapple Puree",
        "Cup", "Sealing Film", "Boba Straw", "Napkin",
    ],
}


# Reads a csv and maps its name_col values to its id_col values, e.g.
# load_id_map(DATA_DIR / "inventory.csv", "item_id", "name") -> {"Black Tea": "1", ...}
def load_id_map(csv_path, id_col, name_col):
    with open(csv_path, newline="") as f:
        reader = csv.DictReader(f)
        return {row[name_col]: row[id_col] for row in reader}


# Main resolves each RECIPES entry to (drink_id, item_id) and writes data/drink_ingredient.csv, e.g.
# "Classic Pearl Milk Tea": ["Black Tea", "Pearls", ...] -> rows (1,1), (1,23), ...
def main():
    drink_id = load_id_map(DATA_DIR / "drink.csv", "drink_id", "name")
    item_id = load_id_map(DATA_DIR / "inventory.csv", "item_id", "name")

    out_path = DATA_DIR / "drink_ingredient.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["drink_id", "item_id"])
        for drink_name, ingredients in RECIPES.items():
            for item_name in ingredients:
                writer.writerow([drink_id[drink_name], item_id[item_name]])


if __name__ == "__main__":
    main()

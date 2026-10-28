import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# item_id of "Sugar Syrup" in inventory.py (14th row)
SUGAR_SYRUP_ITEM_ID = 14

# (item_id, percent)
# 0% uses no sugar, so its item_id is None (written as an empty cell)

# sweetness_id is assigned by position (1-indexed) below - generate_sales.py
# references these ids, so don't reorder rows without updating it.
SWEETNESS = [
    (None, 0),
    (SUGAR_SYRUP_ITEM_ID, 30),
    (SUGAR_SYRUP_ITEM_ID, 50),
    (SUGAR_SYRUP_ITEM_ID, 80),
    (SUGAR_SYRUP_ITEM_ID, 100),
]


# Main writes all the data from SWEETNESS, with an added sweetness_id, to data/sweetness.csv
def main():
    out_path = DATA_DIR / "sweetness.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["sweetness_id", "item_id", "percent"])
        for sweetness_id, (item_id, percent) in enumerate(SWEETNESS, start=1):
            writer.writerow([sweetness_id, item_id, percent])


if __name__ == "__main__":
    main()
import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# item_id of "Ice" in inventory.py (33rd row)
ICE_ITEM_ID = 33

# (item_id, name)
# No Ice uses no inventory item, so its item_id is None (written as an empty cell)

# ice_level_id is assigned by position (1-indexed) below - generate_sales.py
# references these ids, so don't reorder rows without updating it.
ICE_LEVELS = [
    (None, "No Ice"),
    (ICE_ITEM_ID, "Less"),
    (ICE_ITEM_ID, "Regular"),
]


# Main writes all the data from ICE_LEVELS, with an added ice_level_id, to data/ice_level.csv
def main():
    out_path = DATA_DIR / "ice_level.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["ice_level_id", "item_id", "name"])
        for ice_level_id, (item_id, name) in enumerate(ICE_LEVELS, start=1):
            writer.writerow([ice_level_id, item_id, name])


if __name__ == "__main__":
    main()
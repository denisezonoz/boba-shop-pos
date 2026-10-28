import csv
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

# (cus_lname, cus_fname)

# cus_id is assigned by position (1-indexed) below - generate_sales.py
# references these ids, so don't reorder rows without updating it.
CUSTOMERS = [
    ("Bibb", "Elisa"),
    ("Zonoz", "Denise"),
    ("Wittman", "Will"),
    ("Conde", "Alan"),
    ("Chen", "Andy"),
    ("Ku", "Eugene"),
    ("Taele", "Paul"),
]


# Main writes all the data from CUSTOMERS, with an added cus_id, to data/customers.csv
def main():
    out_path = DATA_DIR / "customers.csv"
    with open(out_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["cus_id", "cus_lname", "cus_fname"])
        for cus_id, (cus_lname, cus_fname) in enumerate(CUSTOMERS, start=1):
            writer.writerow([cus_id, cus_lname, cus_fname])


if __name__ == "__main__":
    main()
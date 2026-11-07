#!/usr/bin/env python3
"""Generate the product burndown chart from scrum.txt.

Parses every leaf (non-epic) backlog item out of scrum.txt — across all
sprints — and plots remaining story points over time against an ideal
burn line from the project start to the Sprint 3 due date.

Usage:
    python product_burndown.py [--scrum-file scrum.txt] [--out product_burndown.png]
"""

import argparse
import re
from datetime import date, timedelta

import matplotlib.pyplot as plt
import matplotlib.dates as mdates

# Fixed project calendar (from scrum.txt / sprint materials docs).
PROJECT_START = date(2026, 10, 27)   # initial commit / Sprint 1 kickoff
SPRINTS = [
    ("Sprint 1", date(2026, 10, 27), date(2026, 11, 2)),
    ("Sprint 2", date(2026, 11, 4), date(2026, 11, 16)),
    ("Sprint 3", date(2026, 11, 16), date(2026, 11, 30)),
]
PROJECT_END = SPRINTS[-1][2]

LEAF_RE = re.compile(
    r"^\s*(SCRUM-\d+)\s*\|\s*(.+?)\s*\|\s*(.+?)\s*\|\s*(.+?)\s*\|\s*(\d+)\s*pts\s*\|\s*(.+?)\s*$"
)


def parse_scrum_file(path):
    """Return a list of dicts for every leaf backlog item (epics excluded).

    A line is a leaf item iff it has a "<N> pts" points field followed by a
    completed-date-or-"-" field; epic/group header lines instead end in
    "Priority: X" and are skipped automatically since they don't match.
    """
    items = []
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            match = LEAF_RE.match(line)
            if not match:
                continue
            scrum_id, title, assignee, status, points, completed = match.groups()
            completed_date = None
            if completed != "-":
                completed_date = date.fromisoformat(completed)
            items.append(
                {
                    "id": scrum_id,
                    "title": title,
                    "assignee": assignee,
                    "status": status,
                    "points": int(points),
                    "completed": completed_date,
                }
            )
    return items


def build_checkpoints():
    """Start/middle/end of each sprint -> at least 9 points on the chart."""
    checkpoints = []
    for name, start, end in SPRINTS:
        mid = start + (end - start) / 2
        checkpoints += [
            (f"{name} start", start),
            (f"{name} mid", mid),
            (f"{name} end", end),
        ]
    return checkpoints


def remaining_points_as_of(items, total_points, as_of):
    done = sum(i["points"] for i in items if i["completed"] and i["completed"] <= as_of)
    return total_points - done


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--scrum-file", default="scrum.txt", help="Path to scrum.txt")
    parser.add_argument("--out", default="product_burndown.png", help="Output image path")
    parser.add_argument(
        "--today",
        default=None,
        help="Override 'today' as YYYY-MM-DD (defaults to the real current date)",
    )
    args = parser.parse_args()

    items = parse_scrum_file(args.scrum_file)
    if not items:
        raise SystemExit(f"No backlog items with story points found in {args.scrum_file}")

    total_points = sum(i["points"] for i in items)
    today = date.fromisoformat(args.today) if args.today else date.today()

    checkpoints = build_checkpoints()

    # Actual line: only plot checkpoints that have already happened, plus
    # "today" itself so the chart always shows the current true state.
    actual_dates, actual_points = [], []
    for _, d in checkpoints:
        if d <= today:
            actual_dates.append(d)
            actual_points.append(remaining_points_as_of(items, total_points, d))
    if today not in actual_dates:
        actual_dates.append(today)
        actual_points.append(remaining_points_as_of(items, total_points, today))
    # keep the actual series sorted and de-duplicated by date
    actual_series = sorted(set(zip(actual_dates, actual_points)))
    actual_dates = [d for d, _ in actual_series]
    actual_points = [p for _, p in actual_series]

    # Ideal line: straight burn from total points at project start to 0 at
    # the Sprint 3 due date, sampled at every checkpoint plus the two ends.
    ideal_dates = sorted({PROJECT_START, PROJECT_END, *(d for _, d in checkpoints)})
    total_days = (PROJECT_END - PROJECT_START).days
    ideal_points = [
        max(0, total_points * (1 - (d - PROJECT_START).days / total_days))
        for d in ideal_dates
    ]

    fig, ax = plt.subplots(figsize=(10, 6))
    ax.plot(ideal_dates, ideal_points, "--", color="gray", label="Ideal burn")
    ax.plot(actual_dates, actual_points, "o-", color="tab:blue", label="Actual remaining")

    for name, d in checkpoints:
        ax.axvline(d, color="lightgray", linewidth=0.8, zorder=0)

    ax.set_title("Team 31 — Product Burndown Chart")
    ax.set_xlabel("Date")
    ax.set_ylabel("Remaining Story Points")
    ax.xaxis.set_major_formatter(mdates.DateFormatter("%b %d"))
    fig.autofmt_xdate(rotation=45)
    ax.set_ylim(bottom=0)
    ax.legend()
    ax.grid(True, linewidth=0.3)

    fig.tight_layout()
    fig.savefig(args.out, dpi=150)
    print(f"Total product backlog points: {total_points}")
    print(f"Remaining as of {today.isoformat()}: {remaining_points_as_of(items, total_points, today)}")
    print(f"Saved chart to {args.out}")


if __name__ == "__main__":
    main()

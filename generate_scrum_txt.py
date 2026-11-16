#!/usr/bin/env python3
"""Regenerate scrum.txt from a Jira CSV export (Jira.csv).

Usage:
    python generate_scrum_txt.py [--csv Jira.csv] [--out scrum.txt]
"""

import argparse
import csv
from datetime import datetime

ASSIGNEE_NAMES = {
    "elisabibb": "Elisa",
    "denisezonoz": "Denise",
    "wwittman": "Will",
    "andyf18": "Andy",
    "alan.conde1358": "Alan",
}

SPRINT_LABELS = {
    "SCRUM Sprint 1": ("SPRINT 1 (ended November 2, 2026)", 1),
    "SCRUM Sprint 2": ("SPRINT 2 (due November 16, 2026)", 2),
    "SCRUM Sprint 3": ("SPRINT 3 (due November 30, 2026)", 3),
}


def display_name(assignee):
    return ASSIGNEE_NAMES.get(assignee, "Unassigned" if not assignee else assignee)


def format_jira_datetime(value):
    if not value:
        return "-"
    dt = datetime.strptime(value, "%d/%b/%y %I:%M %p")
    return dt.date().isoformat()


def issue_num(key):
    return int(key.split("-")[1])


def load_issues(csv_path):
    with open(csv_path, newline="", encoding="utf-8-sig") as f:
        rows = list(csv.DictReader(f))

    issues = {}
    for r in rows:
        key = r["Issue key"]
        sprint = r["Sprint"]
        if sprint not in SPRINT_LABELS:
            continue  # skip Sprint 0 / unsprinted noise (e.g. stray draft tickets)
        points_raw = r["Custom field (Story point estimate)"].strip()
        issues[key] = {
            "key": key,
            "type": r["Issue Type"],
            "title": r["Summary"].strip(),
            "assignee": display_name(r["Assignee"].strip()),
            "status": r["Status"].strip(),
            "priority": r["Priority"].strip() or "Medium",
            "points": int(float(points_raw)) if points_raw else None,
            "completed": format_jira_datetime(r["Resolved"].strip()),
            "created": format_jira_datetime(r["Created"].strip()),
            "parent": r["Parent key"].strip(),
            "sprint": sprint,
        }
    return issues


def leaf_line(issue, indent=""):
    return (
        f"{indent}{issue['key']} | {issue['title']} | {issue['assignee']} | "
        f"{issue['status']} | {issue['points']} pts | {issue['completed']} | {issue['created']}"
    )


def epic_line(issue):
    return (
        f"{issue['key']} | {issue['title']} | {issue['assignee']} | "
        f"{issue['status']} | Priority: {issue['priority']}"
    )


def render_sprint1(issues):
    leaves = sorted(
        (i for i in issues.values() if i["sprint"] == "SCRUM Sprint 1" and i["type"] == "Subtask"),
        key=lambda i: issue_num(i["key"]),
    )
    return "\n".join(leaf_line(i) for i in leaves)


def render_epic_sprint(issues, sprint_key):
    epics = sorted(
        (i for i in issues.values() if i["sprint"] == sprint_key and i["type"] == "Feature"),
        key=lambda i: issue_num(i["key"]),
    )
    lines = []
    for epic in epics:
        lines.append(epic_line(epic))
        children = sorted(
            (i for i in issues.values() if i["parent"] == epic["key"]),
            key=lambda i: issue_num(i["key"]),
        )
        if not children:
            lines.append("  (no subtasks yet)")
        for child in children:
            lines.append(leaf_line(child, indent="  "))
        lines.append("")
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--csv", default="Jira.csv")
    parser.add_argument("--out", default="scrum.txt")
    args = parser.parse_args()

    issues = load_issues(args.csv)
    today = datetime.now().date().isoformat()

    out = []
    out.append("TEAM 31 - CSCE 331 PROJECT 3 - ALL SCRUM ITEMS")
    out.append(f"As of {today} (generated from Jira.csv by generate_scrum_txt.py)")
    out.append("Format: SCRUM-ID | Title | Assignee | Status | Points | Completed | Created")
    out.append("  - Epic/group header rows carry \"Priority: X\" instead of Points/Completed/Created.")
    out.append("  - Completed is the date (YYYY-MM-DD) Jira recorded the item as Resolved, or \"-\" if not done yet.")
    out.append("  - Created is the date (YYYY-MM-DD) Jira recorded the item as added to the backlog.")
    out.append("")
    out.append("=" * 50)
    out.append(SPRINT_LABELS["SCRUM Sprint 1"][0])
    out.append("=" * 50)
    out.append("")
    out.append(render_sprint1(issues))
    out.append("")
    out.append("=" * 50)
    out.append(SPRINT_LABELS["SCRUM Sprint 2"][0])
    out.append("=" * 50)
    out.append("")
    out.append(render_epic_sprint(issues, "SCRUM Sprint 2"))
    out.append("=" * 50)
    out.append(SPRINT_LABELS["SCRUM Sprint 3"][0])
    out.append("=" * 50)
    out.append("")
    out.append(render_epic_sprint(issues, "SCRUM Sprint 3"))
    out.append("")

    with open(args.out, "w", encoding="utf-8") as f:
        f.write("\n".join(out))
    print(f"Wrote {args.out} from {len(issues)} Jira issues")


if __name__ == "__main__":
    main()

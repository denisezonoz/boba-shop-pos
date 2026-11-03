# Sprint 1 — Sprint Test Plan (SCRUM-90)

Due: Nov 2, 2026
Production URL: `https://project3-team31.onrender.com`

This plan outlines the steps in a repeatable way to verify every Sprint 1 item **before** it is shown in a demo.

---

## 1. How to Use This Plan

1. Run all tests against the **deployed Render site** (not just localhost) for anything customer/grader-facing. Items that touch deployment or env vars can only be fully verified there.
2. Work in the order of the **Pre-Demo Checklist** (Section 2). Smoke tests first, then feature tests, then regression.
3. For each test case, mark `[x]` Pass or `[!]` Fail and note the tester's name and date.
4. **Any failure is filed as a GitHub issue** (title: `[TEST-ID] short description`) and linked to the SCRUM ticket. Do not demo a feature with an open Critical/High bug.
5. A feature is **demo-ready** only when every test case under it passes.
6. After any fix is pushed, re-run that feature's tests plus the Regression Suite (Section 9).

**Test environments / devices**

| Env | Use |
|---|---|
| Desktop browser (Chrome) at ≥1280px wide | Manager Display, Portal Hub desktop layout |
| Desktop browser in devtools mobile mode (~375px) | Portal Hub mobile layout |
| Touch device (tablet/phone or touchscreen laptop) | Cashier Display, Portal Hub touch check |
| Second Google account NOT on the allowlist | OAuth negative tests |
| Incognito/private window | Signed-out / "Guest" behavior |

**Severity guide:** Critical = blocks demo or breaks login/orders · High = acceptance criterion fails · Medium = works but wrong/awkward · Low = cosmetic.

---

## 2. Pre-Demo Checklist

- [ ] Latest `main` is deployed on Render and the site loads
- [ ] Render env vars set (`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI`, `ALLOWED_EMAILS`)
- [ ] Smoke tests (Section 3) pass
- [ ] All feature sections below pass for items being demoed
- [ ] Regression Suite (Section 9) pass
- [ ] Jira statuses and time logs are up to date (SCRUM-50)
- [ ] No open Critical/High GitHub issues
- [ ] Demo test data is seeded (a few menu items with prices, a few past orders for reports)

---

## 3. Smoke Tests (run first, 5 minutes)

| ID | Steps | Expected | Result |
|---|---|---|---|
| SMK-1 | Open production URL | Portal Hub loads with no login prompt | [ ] |
| SMK-2 | Click each button on Portal Hub | Each goes to its page without a 404/500 | [ ] |
| SMK-3 | Sign in with grader account | Lands signed in; header shows name/avatar | [ ] |
| SMK-4 | Submit one order from Cashier Display | Success confirmation shown | [ ] |
| SMK-5 | Open Manager Display | Menu items table renders | [ ] |

---

## 4. SCRUM-32 / SCRUM-23 — Project Setup & Deployment

### SCRUM-41 — GitHub Repo Setup
| ID | Steps | Expected | Result |
|---|---|---|---|
| GH-1 | Open the repo on GitHub | Repo lives under the class org, not a personal account | [ ] |
| GH-2 | Check Settings → Collaborators | Elisa, Denise, Will, Andy, Alan all have write access | [ ] |
| GH-3 | Inspect repo root | `.gitignore` and base project structure are committed | [ ] |
| GH-4 | Search repo for `.env` | `.env` is NOT committed; `.env.example` is | [ ] |

### SCRUM-43 / SCRUM-45–51 / SCRUM-86–90 — Repo & Written Materials
| ID | Steps | Expected | Result |
|---|---|---|---|
| DOC-1 | Open `sprint1_scrum_TODO.md` | Populated with per-person breakdown; each task appears in exactly one section | [ ] |
| DOC-2 | Open `sprint1_burndown.md` | Burndown checkpoint tables populated | [ ] |
| DOC-3 | Open `sprint1_materials_template.md` | Meetings 1–3 each have agenda, minutes, and task assignment table in the correct "SCRUM Meeting #" section | [ ] |
| DOC-4 | Check Product Backlog section | Real table (id, description, priority, dependencies, story points, status), current, not a screenshot | [ ] |
| DOC-5 | Check Sprint Backlog section | Real table (story points, assignee, actual time, status) plus per-member completed-story-points summary | [ ] |
| DOC-6 | Check Retrospective Summary | ~250 words; covers what went right/wrong, process/backlog changes, whether goals were met | [ ] |
| DOC-7 | Check Burndown Charts | Sprint chart (ideal + actual, ≥5 data points) and product chart (ideal + actual) both present | [ ] |
| DOC-8 | Check Sprint Test Plan section | This plan is pasted in | [ ] |
| DOC-9 | Check Sprint 2 planning | Sprint 2 meeting schedule drafted and backlog scope outlined | [ ] |
| DOC-10 | Check meeting schedule | 3 meetings on different days, after backlog was set, ≤15 min each | [ ] |

### SCRUM-76 / 77 / 40 / 42 — Jira Planning & Assigning
| ID | Steps | Expected | Result |
|---|---|---|---|
| JIRA-1 | Open Jira board | Sprint 1 items exist as parent cards with priorities set | [ ] |
| JIRA-2 | Inspect parent cards | Broken into subtasks where applicable | [ ] |
| JIRA-3 | Filter subtasks by assignee = Unassigned | Zero results (note: SCRUM-64 currently shows "Assignee: Unassigned" in the TODO — fix) | [ ] |
| JIRA-4 | Check each member | Every member has ≥1 subtask | [ ] |
| JIRA-5 | Check Jira statuses/time | Statuses match reality; actual time logged on worked tickets (SCRUM-50) | [ ] |

### SCRUM-54 — Archive Old Code Files
| ID | Steps | Expected | Result |
|---|---|---|---|
| ARC-1 | Look in the archive location | Old/prior-project code is there (moved, not deleted) | [ ] |
| ARC-2 | Check the active build path / imports | Nothing references archived files | [ ] |
| ARC-3 | Load the live site | Site works exactly as before; no missing-file errors in console | [ ] |

### SCRUM-52 / 53 — Base Program & Render Deployment
| ID | Steps | Expected | Result |
|---|---|---|---|
| DEP-1 | Open production URL in incognito | Site loads over HTTPS | [ ] |
| DEP-2 | Push a trivial change to `main` (or trigger deploy) | Render rebuilds and the change appears live | [ ] |
| DEP-3 | Open browser console on each page | No 404s for assets, no uncaught errors | [ ] |
| DEP-4 | Fresh clone, follow README setup | Base program runs locally | [ ] |

---

## 5. SCRUM-16 — Portal Hub

### SCRUM-55 / 56 / 57 — Base Portal Hub, UI Polish, Testing
| ID | Steps | Expected | Result |
|---|---|---|---|
| HUB-1 | Open the Portal Hub signed out (incognito) | Loads with no password/login wall | [ ] |
| HUB-2 | Read the page title / browser tab | Vendor name with team name in parentheses | [ ] |
| HUB-3 | Count buttons | One clearly labeled button per required view (Manager Dashboard, Cashier Screen) | [ ] |
| HUB-4 | Click each button | Goes directly to that view (one-way link, no intermediate page) | [ ] |
| HUB-5 | Search other pages for links to Manager/Cashier | Portal Hub is the only page linking directly to the other required views | [ ] |
| HUB-6 | Tap buttons on a touch device | Buttons are large enough and respond to touch | [ ] |
| HUB-7 | View at desktop width (≥1280px) | Layout clean, nothing overflows | [ ] |
| HUB-8 | View at mobile width (~375px) | Layout adapts, no horizontal scroll, buttons usable | [ ] |
| HUB-9 | Visual review | Page is simple; no unnecessary styling or complexity | [ ] |
| HUB-10 | Click Manager/Cashier while signed out | Redirected to sign-in (see AUTH-9), Hub itself stays open | [ ] |

---

## 6. SCRUM-18 — Google OAuth Login

### SCRUM-58 — Acquire OAuth Variables
| ID | Steps | Expected | Result |
|---|---|---|---|
| OA-1 | Check Google Cloud Console | OAuth 2.0 Client ID exists, type = Web application | [ ] |
| OA-2 | Check authorized redirect URIs | Includes both local and `https://project3-team31.onrender.com/oauth/callback` | [ ] |
| OA-3 | Check repo | `.env` not committed; `.env.example` documents all variable names (no real secrets) | [ ] |
| OA-4 | Sign in as `reveille.bubbletea@gmail.com` | Login succeeds (grader account supported) | [ ] |

### SCRUM-84 — Render Env Variables
| ID | Steps | Expected | Result |
|---|---|---|---|
| ENV-1 | Render dashboard → Environment | `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI`, `ALLOWED_EMAILS` all set with production values | [ ] |
| ENV-2 | Check `GOOGLE_REDIRECT_URI` | Exactly `https://project3-team31.onrender.com/oauth/callback` | [ ] |
| ENV-3 | Check `ALLOWED_EMAILS` | Comma-separated and includes the grader account and all team emails | [ ] |

### SCRUM-59 / 61 / 60 — OAuth Backend, Frontend, End-to-End
| ID | Steps | Expected | Result |
|---|---|---|---|
| AUTH-1 | Click the login button | Redirects to Google's consent/sign-in screen | [ ] |
| AUTH-2 | Complete sign-in with an allowlisted account | Callback succeeds; redirected to the correct page after login | [ ] |
| AUTH-3 | After login, call `/api/me` | Returns the signed-in user's info | [ ] |
| AUTH-4 | Sign in as `reveille.bubbletea@gmail.com` end-to-end | Succeeds | [ ] |
| AUTH-5 | Cancel/deny on Google's consent screen | Handled gracefully (no crash or stack trace) | [ ] |
| AUTH-6 | Visit `/oauth/callback` directly with no/invalid `code` | Error handled; no session created | [ ] |
| AUTH-7 | Signed out, open `/cashier.html` | Blocked / redirected to sign-in | [ ] |
| AUTH-8 | Signed out, open `/manager.html` and `/kitchen.html` | Blocked / redirected to sign-in | [ ] |
| AUTH-9 | Signed out, open Portal Hub and Customer Kiosk | Both load normally with no sign-in | [ ] |
| AUTH-10 | Signed in, open `/cashier.html`, `/manager.html`, `/kitchen.html` | All load | [ ] |

### SCRUM-81 — Session ID Fix
| ID | Steps | Expected | Result |
|---|---|---|---|
| SES-1 | Before login, copy the session cookie value | Value recorded | [ ] |
| SES-2 | Sign in, then compare session cookie | Session ID is different after login | [ ] |
| SES-3 | Set the old (pre-login) cookie in a different browser and visit `/cashier.html` | Not authenticated; blocked | [ ] |

### SCRUM-82 — Allow List Fix
| ID | Steps | Expected | Result |
|---|---|---|---|
| ALW-1 | Sign in with a Google account NOT in `ALLOWED_EMAILS` | **403** returned | [ ] |
| ALW-2 | After ALW-1, call `/api/me` and visit `/cashier.html` | Still signed out; no session established | [ ] |
| ALW-3 | Sign in with an allowlisted account | Succeeds | [ ] |
| ALW-4 | Test email with different capitalization / extra spaces in env var | Behaves sensibly (document result) | [ ] |

### SCRUM-83 — Profile Feature
| ID | Steps | Expected | Result |
|---|---|---|---|
| PRF-1 | Signed in, view page header | Google profile picture and name shown | [ ] |
| PRF-2 | Signed out (incognito), view header | Shows "Guest" | [ ] |
| PRF-3 | Check network tab on page load | Header data comes from `/api/me` | [ ] |
| PRF-4 | Visit Portal Hub, Cashier, Manager, Kiosk | Header badge appears on every page | [ ] |

### SCRUM-85 — Sign-out Capability
| ID | Steps | Expected | Result |
|---|---|---|---|
| OUT-1 | Signed in, look at header | "Sign out" link next to name/avatar | [ ] |
| OUT-2 | Click "Sign out" | Calls `/oauth/logout`; session cleared in one click (no detour via `/login.html`) | [ ] |
| OUT-3 | After sign-out, header | Shows "Guest" | [ ] |
| OUT-4 | After sign-out, open `/cashier.html` | Blocked / redirected to sign-in | [ ] |
| OUT-5 | After sign-out, press browser Back | Protected page content is not usable | [ ] |

### SCRUM-80 / 79 — PR Reviews
| ID | Steps | Expected | Result |
|---|---|---|---|
| PR-1 | Open the OAuth PR | Reviewed against SCRUM-59/61 acceptance criteria; comments left or approved | [ ] |
| PR-2 | Open the Cashier Display PR | Reviewed against the relevant subtask's criteria; comments left or approved/merged | [ ] |
| PR-3 | Check reviewers on pushed fixes | Required reviewer (Denise/Alan/Elisa per ticket) approved | [ ] |

---

## 7. SCRUM-29 — Cashier Display

*Test on a touch device, on the deployed site, signed in.*

| ID | Ticket | Steps | Expected | Result |
|---|---|---|---|---|
| CSH-1 | SCRUM-69 | Review notes on Project 2 cashier features | Features listed, with carry-over vs. simplified/cut decisions noted | [ ] |
| CSH-2 | SCRUM-66 | Browse menu and tap items | Items are selectable and added to the current order | [ ] |
| CSH-3 | SCRUM-66 | Use entirely by touch | No hover-only or tiny controls; everything reachable | [ ] |
| CSH-4 | SCRUM-62 | Increase quantity of an item in the order | Quantity updates and total updates before checkout | [ ] |
| CSH-5 | SCRUM-62 | Decrease quantity / remove an item | Item changes or disappears; total updates | [ ] |
| CSH-6 | SCRUM-62 | Remove all items | Empty-order state handled; checkout not allowed | [ ] |
| CSH-7 | SCRUM-67 | Tap "submit order" | Order is finalized and sent; success state shown | [ ] |
| CSH-8 | SCRUM-67 | Try to submit an empty order | Blocked with a clear message | [ ] |
| CSH-9 | SCRUM-67 | Double-tap submit quickly | Only one order is created | [ ] |
| CSH-10 | SCRUM-65 | Complete checkout | Summary shows items, quantities, and total matching what was entered | [ ] |
| CSH-11 | SCRUM-63 | Review layout on the behind-the-counter screen | Legible, touch-friendly, style consistent with the rest of the site (colors, fonts, spacing) | [ ] |
| CSH-12 | SCRUM-68 | Note inventory for an item, submit an order containing it, re-check | Inventory decreased by the ordered quantity | [ ] |
| CSH-13 | SCRUM-68 | Submit an order, open sales reporting data/report | New order appears in sales data with correct total | [ ] |
| CSH-14 | SCRUM-68 | Submit orders with multiple items and quantities | Every item's inventory is decremented correctly | [ ] |
| CSH-15 | SCRUM-29 | Submit order, then check database directly | Order record exists and matches the UI | [ ] |
| CSH-16 | SCRUM-29 | Open `/cashier.html` signed out | Blocked (see AUTH-7) | [ ] |

**Parent SCRUM-29 demo-ready when:** CSH-2 through CSH-15 pass. *(Currently 2/5 subtasks done: SCRUM-68 remains.)*

---

## 8. SCRUM-30 — Manager Display

*Test on desktop with keyboard and mouse, signed in.*

| ID | Ticket | Steps | Expected | Result |
|---|---|---|---|---|
| MGR-1 | SCRUM-64 | Review notes on Project 2 manager features | Features listed, with carry-over vs. simplified/cut decisions noted | [ ] |
| MGR-2 | SCRUM-70 | Open Manager Display | List/table of current menu items and prices shown | [ ] |
| MGR-3 | SCRUM-70 | Check against the database | Items and prices shown match the DB | [ ] |
| MGR-4 | SCRUM-70 | Use keyboard (Tab/Enter) and mouse | Fully usable on a regular office screen | [ ] |
| MGR-5 | SCRUM-71 | Add a new item with name and price | Item saved | [ ] |
| MGR-6 | SCRUM-71 | Check the menu view right after saving | New item appears immediately, without a manual refresh | [ ] |
| MGR-7 | SCRUM-71 | Add item with blank name, negative price, or non-numeric price | Rejected with a clear error; nothing saved | [ ] |
| MGR-8 | SCRUM-71 | Open Cashier Display after adding an item | New item is available to order | [ ] |
| MGR-9 | SCRUM-72 | Edit an item's name | Name updates | [ ] |
| MGR-10 | SCRUM-72 | Edit an item's price | Price updates | [ ] |
| MGR-11 | SCRUM-72 | Reload the page | Updated values persist | [ ] |
| MGR-12 | SCRUM-72 | Edit with invalid values | Rejected with a clear error; old values kept | [ ] |
| MGR-13 | SCRUM-73 | Open the reports section | List of existing day-to-day reports shown | [ ] |
| MGR-14 | SCRUM-73 | Open with no reports yet | Friendly empty state, no errors | [ ] |
| MGR-15 | SCRUM-74 | Create a report for a single day | Report generated with correct sales/inventory data | [ ] |
| MGR-16 | SCRUM-74 | Create a report for a date range | Report covers the selected range | [ ] |
| MGR-17 | SCRUM-74 | Create report for a range with no orders | Handled gracefully (empty/zero report) | [ ] |
| MGR-18 | SCRUM-74 | Cross-check report totals against orders submitted in CSH tests | Totals match | [ ] |
| MGR-19 | SCRUM-74 | Confirm the day-to-day reports needed for sales and inventory exist | All required report types supported | [ ] |
| MGR-20 | SCRUM-75 | Open the visualization report | At least one report renders as a chart (not just a table) | [ ] |
| MGR-21 | SCRUM-75 | Verify chart data against the table/DB | Values match; axes and labels readable | [ ] |
| MGR-22 | SCRUM-30 | Open `/manager.html` signed out | Blocked (see AUTH-8) | [ ] |

**Parent SCRUM-30 demo-ready when:** MGR-2 through MGR-21 pass. *(Currently 1/7 subtasks done: SCRUM-70 through SCRUM-75 remain.)*

---

## 9. Regression Suite (re-run after every merge to `main`)

| ID | Check | Result |
|---|---|---|
| REG-1 | SMK-1 through SMK-5 all pass | [ ] |
| REG-2 | Portal Hub open to all; Manager/Cashier/Kitchen require sign-in; Kiosk open | [ ] |
| REG-3 | Sign-in, header profile, and sign-out all work | [ ] |
| REG-4 | Non-allowlisted account still gets 403 | [ ] |
| REG-5 | Cashier: add item, edit item, submit, summary all work | [ ] |
| REG-6 | Manager: menu view shows current items | [ ] |
| REG-7 | No new console errors on any page | [ ] |

---

## 10. Cross-Cutting Checks

| ID | Check | Expected | Result |
|---|---|---|---|
| X-1 | Open each page on desktop and mobile widths | No broken layout or horizontal scroll | [ ] |
| X-2 | Check each page's console and network tabs | No errors; no secrets or tokens exposed in client code | [ ] |
| X-3 | Test on a second browser (e.g., Firefox or Safari) | Core flows still work | [ ] |
| X-4 | Cold-start the Render service (after idle) | Site eventually loads; demo plan accounts for the delay | [ ] |

---

## 11. Demo-Readiness Sign-off

| Feature | Tester | Date | Pass? | Open issues |
|---|---|---|---|---|
| Project Setup / Deployment | | | [ ] | |
| Portal Hub (SCRUM-16) | | | [ ] | |
| Google OAuth (SCRUM-18) | | | [ ] | |
| Cashier Display (SCRUM-29) | | | [ ] | |
| Manager Display (SCRUM-30) | | | [ ] | |
| Written Materials (SCRUM-44) | | | [ ] | |

## 12. Bug Report Template (GitHub issue)

```
Title: [TEST-ID] Short description
Related ticket: SCRUM-###
Environment: Production / Local — browser + device
Steps to reproduce:
1.
2.
Expected:
Actual:
Severity: Critical / High / Medium / Low
Screenshot/console output:
```

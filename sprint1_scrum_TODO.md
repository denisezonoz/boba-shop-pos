# Sprint 1 — Task TODO (Part 1)

Due: Nov 2, 2026

> **How to use this doc:** All new scrum features and subtasks go into a person's **Backlog** first. Once a task is finished, move it — don't copy it — out of Backlog and into the **Done by Meeting #** section for whichever meeting it was done by, so each task only appears in one place at a time. Add acceptance criteria as necessary. This document exists to track work completed over time — timelines, a description of the work done, and acceptance criteria for each item.

---

## ELISA

### Backlog

_None yet._

### Done by Meeting 1

**SCRUM-32 — Project Setup**

- **SCRUM-77 — Subtask Assigning**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-76
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Every Sprint 1 subtask on the board has exactly one assignee
    - No subtask is left unassigned by the time the sprint backlog is finalized

- **SCRUM-41 — GitHub Repo Setup**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1.5h / 1h
  - Acceptance criteria:
    - Repo created in the class org (not a personal account)
    - All team members added with write access
    - `.gitignore` and base project structure committed

- **SCRUM-43 — Sprint 1 Repo Todo**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-41
  - Story points: 2
  - Est. time / Actual time: 2h / 2.5h
  - Acceptance criteria:
    - `sprint1_scrum_TODO.md` created and populated with the per-person task breakdown
    - `sprint1_burndown.md` created and populated with the burndown checkpoint tables

- **SCRUM-76 — Jira Board Planning**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 2h / 2h
  - Acceptance criteria:
    - Sprint 1 backlog items exist on the board as parent cards with priorities set
    - Parent cards are broken into subtasks where applicable

**SCRUM-23 — Deployment**

- **SCRUM-54 — Archive Old Code Files**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-41
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Unused/outdated code (e.g. prior-project leftovers) moved to an archive location, not deleted
    - Archived code is out of the active build path and doesn't affect the live deployment

**SCRUM-44 — Written Materials**

- **SCRUM-45 — Meeting 1 Documentation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Meeting 1's agenda, minutes, and task assignment table are written up in `sprint1_materials_template.md`

- **SCRUM-48 — Meeting Scheduling**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - All 3 Sprint 1 SCRUM meetings are scheduled on different days after the backlog was set, 15 minutes or less each

### Done by Meeting 2

**SCRUM-18 — API: Google OAuth login**

- **SCRUM-58 — Acquire Google OAuth API variables**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / 1h
  - Acceptance criteria:
    - Google Cloud project has an OAuth 2.0 Client ID (web application type)
    - Client ID, Client Secret, and redirect URI(s) obtained
    - Credentials stored in `.env` (not committed) and documented in `.env.example`
    - Login flow must successfully accommodate `reveille.bubbletea@gmail.com` (grader test account)

**SCRUM-16 — Portal Hub**

- **SCRUM-57 — Test Portal Hub**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-55
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1h
  - Acceptance criteria:
    - One clickable, labeled button per required interface view (Manager Dashboard, Cashier Screen), each a one-way direct link to that view
    - Page title is the vendor name with the team name in parentheses
    - Page is not password-protected
    - Page stays simple — no unnecessary styling/complexity
    - Confirmed this is the only page that links directly to the other required interface views
    - Checked on touch input (internal-user, touch-first page)
    - Layout checked at both desktop and mobile widths
    - Any bugs found are filed as GitHub issues
  - Reviewer (if fixes get pushed): Denise

**SCRUM-78 — PR Reviews**

- **SCRUM-79 — Cashier Display PR 1**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-62
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - PR reviewed against the relevant Cashier Display subtask's acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-44 — Written Materials**

- **SCRUM-46 — Meeting 2 Documentation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Meeting 2's agenda, minutes, and task assignment table are written up in `sprint1_materials_template.md`

### Done by Meeting 3

**SCRUM-18 — API: Google OAuth login**

- **SCRUM-59 — Implement Google OAuth Backend**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-58
  - Story points: 5
  - Est. time / Actual time: 3h / 2.5h
  - Acceptance criteria:
    - Backend handles the OAuth callback and token exchange
    - Authenticated session/user is established server-side
    - `/cashier.html`, `/manager.html`, and `/kitchen.html` require a signed-in session; Portal Hub and Customer Kiosk stay open to everyone (rubric requires the Portal Hub to have no password protection)
  - Reviewer (if pushed): Denise or Alan

- **SCRUM-61 — Implement Google OAuth Frontend**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-58
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1h
  - Acceptance criteria:
    - Login button/flow is wired to Google OAuth on the frontend
    - User is redirected/handled correctly after a successful login
  - Reviewer (if pushed): Denise

- **SCRUM-81 — Session ID fix**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-59
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Session id is rotated right after a successful Google sign-in, before the user's email/name are stored
    - A session id observed before login can't be reused as an authenticated session afterward

- **SCRUM-82 — Allow list fix**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-59
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Sign-in is restricted to emails listed in the comma-separated `ALLOWED_EMAILS` env var
    - A Google account that signs in successfully but isn't on the allowlist gets a 403, before any session is established

- **SCRUM-83 — Profile Feature**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-59
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Page header shows the signed-in user's Google profile picture and name, or "Guest" when signed out
    - Status is pulled live from `/api/me` and shown on every page

- **SCRUM-85 — Add sign-out Capability**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-83
  - Story points: 1
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Header badge shows a direct "Sign out" link next to the signed-in user's name/avatar
    - Clicking it calls `/oauth/logout`, which clears the session in one click (no detour through `/login.html`)

**SCRUM-44 — Written Materials**

- **SCRUM-47 — Meeting 3 Documentation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Meeting 3's agenda, minutes, and task assignment table are written up in `sprint1_materials_template.md`

- **SCRUM-49 — Sprint 2 Planning**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Sprint 2 SCRUM meeting schedule is drafted
    - Sprint 2 backlog scope is outlined

- **SCRUM-51 — Meeting Documentation in Template**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-45, SCRUM-46, SCRUM-47
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Each meeting's agenda, minutes, and task assignment table are pasted into the correct "SCRUM Meeting #" section of `sprint1_materials_template.md`

- **SCRUM-87 — Product Backlog**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Product backlog table (id, description, priority, dependencies, story points, status) is current as of the end of the sprint
    - Pasted into `sprint1_materials_template.md`'s Product Backlog section as a real table, not a screenshot

- **SCRUM-88 — Sprint Backlog**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Sprint backlog table (story points, assignee, actual time spent, status) is current as of the end of the sprint
    - Includes the per-member completed-story-points summary table
    - Pasted into `sprint1_materials_template.md`'s Sprint Backlog section as a real table, not a screenshot

---

## DENISE

### Backlog

_None yet._

### Done by Meeting 1

**SCRUM-32 — Project Setup**

- **SCRUM-40 — User story planning (finish Scrum board)**
  - Status: [x] Done
  - Priority: Medium
  - Collaborator: Elisa
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 2h / 2h
  - Acceptance criteria:
    - Remaining Sprint 1 user stories are written and added to the Jira/Scrum board
    - Board reflects the full Sprint 1 scope, ready for subtask breakdown

- **SCRUM-42 — Task Assigning (assign subtasks to everyone)**
  - Status: [x] Done
  - Priority: Medium
  - Collaborator: Elisa
  - Dependencies: SCRUM-40
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Every team member (Elisa, Denise, Will, Andy, Alan) has at least one assigned subtask for Sprint 1
    - No subtask on the board is left unassigned

**SCRUM-23 — Deployment**

- **SCRUM-52 — Make Base Program Outline**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-41
  - Story points: 3
  - Est. time / Actual time: 3h / 3.5h

- **SCRUM-53 — Deploy Base Website on Render**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: SCRUM-52
  - Story points: 5
  - Est. time / Actual time: 0.5h / 0.5h

### Done by Meeting 2

**SCRUM-16 — Portal Hub**

- **SCRUM-55 — Base Portal Hub Deployed**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-53
  - Story points: 3
  - Est. time / Actual time: 3h / 3h

- **SCRUM-56 — UI Polishing**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-55
  - Story points: 2
  - Est. time / Actual time: 2h / 1.5h

### Done by Meeting 3

**SCRUM-18 — API: Google OAuth login**

- **SCRUM-84 — Update Render env variables**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-58
  - Story points: 1
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET, GOOGLE_REDIRECT_URI, and ALLOWED_EMAILS are set in Render's Environment tab with production values
    - Production redirect URI points at `https://project3-team31.onrender.com/oauth/callback`

- **SCRUM-60 — Test Google OAuth**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-59, SCRUM-61
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Login flow works end-to-end (frontend + backend)
    - Login succeeds for `reveille.bubbletea@gmail.com` (grader test account)
    - Any bugs found are filed as GitHub issues

**SCRUM-78 — PR Reviews**

- **SCRUM-80 — Google OAuth PR Review 1**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-59, SCRUM-61
  - Story points: 1
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - PR reviewed against the Google OAuth backend/frontend subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-44 — Written Materials**

- **SCRUM-86 — Retrospective Summary**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - ~250-word retrospective covering what went right/wrong, process/backlog changes, and whether sprint goals were met
    - Pasted into `sprint1_materials_template.md`'s Retrospective Summary section

- **SCRUM-89 — Burndown Charts**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Sprint burndown chart (ideal + actual, remaining story points, at least 5 data points) generated and pasted in
    - Product burndown chart (ideal + actual) generated and pasted in

---

## WILL

### Backlog

**SCRUM-29 — Cashier Display**
  - Status: [ ] To Do (2/5 subtasks done)
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 8
  - Est. time / Actual time: TBD / TBD
  - Description: Behind-the-counter employee screen for taking customer orders; simplified version of the Project 2 cashier interface. Experienced power user, touch input, private screen behind the counter.
  - Acceptance criteria:
    - Users can submit orders
    - Screen represents the real-world cashier/behind-the-counter view
    - Every submitted order directly affects sales reporting and inventory in the database

### Done by Meeting 1

- **SCRUM-62 — Add Editing Items in Current Order**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 2h / 2h
  - Acceptance criteria:
    - Cashier can change the quantity of or remove an item already added to the current order
    - Changes are reflected in the order total before checkout

- **SCRUM-69 — Review existing cashier features**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Project 2 cashier interface's features are reviewed and listed
    - Notes on which features carry over vs. get simplified/cut for this sprint's Cashier Display

### Done by Meeting 2

- **SCRUM-65 — Display Order Summary after Checkout**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-62
  - Story points: 2
  - Est. time / Actual time: 2h / 2h
  - Acceptance criteria:
    - After checkout, cashier sees a summary of the submitted order (items, quantities, total)

- **SCRUM-63 — Cashier Frontend Styling**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 3
  - Est. time / Actual time: 0.5h / 0.5h
  - Acceptance criteria:
    - Layout is legible and usable via touch on a behind-the-counter screen
    - Visual style is consistent with the rest of the site (colors, fonts, spacing)

- **SCRUM-66 — Build Order Entry UI**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 5
  - Est. time / Actual time: 3h / 2.5h
  - Acceptance criteria:
    - Cashier can browse/select menu items and add them to the current order
    - Works with touch input on a behind-the-counter layout

### Done by Meeting 3

**SCRUM-44 — Written Materials**

- **SCRUM-50 — Everyone updates their Jira statuses and logs time spent**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Every team member's tickets reflect their real current status (To Do / In Progress / Done) before each meeting
    - Actual time spent is logged on tickets that have been worked

- **SCRUM-90 — Sprint Test Plan**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Testing approach and acceptance criteria for each Sprint 1 backlog item are written up
    - Pasted into `sprint1_materials_template.md`'s Sprint Test Plan section

---

## ANDY

### Backlog

**SCRUM-44 — Written Materials**

- **SCRUM-50 — Everyone updates their Jira statuses and logs time spent**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Every team member's tickets reflect their real current status (To Do / In Progress / Done) before each meeting
    - Actual time spent is logged on tickets that have been worked

**SCRUM-29 — Cashier Display**

- **SCRUM-68 — Wire Order Submission to Sales Reporting & Inventory**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-67
  - Story points: 5
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Every submitted order writes to the sales reporting data
    - Every submitted order decrements inventory for the items ordered
  - Reviewer (if pushed): Elisa or Alan (backend/DB touch)

**SCRUM-30 — Manager Display**

- **SCRUM-71 — Menu Item Add**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-70
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Manager can add a new menu item with a name and price
    - New item appears in the menu item view immediately after saving

- **SCRUM-72 — Menu Item Update**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-70
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Manager can edit an existing menu item's name and/or price
    - Updated values persist and reflect in the menu item view

### Done by Meeting 1

- **SCRUM-67 — Submit Order Action**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-62 (editing current order should land first)
  - Story points: 3
  - Est. time / Actual time: 1hr / 1hr
  - Acceptance criteria:
    - A clear "submit order" action finalizes and sends the current order
    - Submitted order is confirmed back to the cashier (success state)

### Done by Meeting 2

_None yet._

### Done by Meeting 3

_None yet._

---

## ALAN

### Backlog

**SCRUM-30 — Manager Display**
  - Status: [ ] To Do (1/7 subtasks done)
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 8
  - Est. time / Actual time: TBD / TBD
  - Description: Office-use dashboard for sales reporting and inventory management; simplified version of the Project 2 manager interface. Familiar end user, keyboard-and-mouse input, private regular screen in an office setting.
  - Acceptance criteria:
    - Users can view, add, and update menu items and prices
    - Users can view and create multiple day-to-day reports
    - At least one report is presented as a visualization

- **SCRUM-70 — Menu Item View**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Manager can see a list/table of current menu items and their prices
    - Works with keyboard-and-mouse input on a regular office screen

- **SCRUM-73 — Reports: View Existing Reports**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: 3
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Manager can view a list of day-to-day reports already generated

- **SCRUM-74 — Reports: Create New Report**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-73
  - Story points: 5
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Manager can generate a new report covering a selected day/date range
    - At least the day-to-day reports needed for sales/inventory are supported

- **SCRUM-75 — Reports: Visualization**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-74
  - Story points: 5
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - At least one report is rendered as a chart/visualization, not just a table

### Done by Meeting 1

- **SCRUM-64 — Review existing manager features**
  - Status: [x] Done
  - Assignee: Unassigned
  - Priority: Medium
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Project 2 manager interface's features are reviewed and listed
    - Notes on which features carry over vs. get simplified/cut for this sprint's Manager Display

### Done by Meeting 2

_None yet._

### Done by Meeting 3

_None yet._

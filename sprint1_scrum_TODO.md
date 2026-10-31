# Sprint 1 — Task TODO (Part 1)

Due: Nov 2, 2026

> **How to use this doc:** All new scrum features and subtasks go into a person's **Backlog** first. Once a task is finished, move it out of Backlog and into the **Done by Meeting #** section for whichever meeting it was done by. Add acceptance criteria as necessary. This document exists to track work completed over time — timelines, a description of the work done, and acceptance criteria for each item.

---

## ELISA

### Backlog

**SCRUM-18 — API: Google OAuth login**

- **SCRUM-58 — Acquire Google OAuth API variables**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Google Cloud project has an OAuth 2.0 Client ID (web application type)
    - Client ID, Client Secret, and redirect URI(s) obtained
    - Credentials stored in `.env` (not committed) and documented in `.env.example`
    - Login flow must successfully accommodate `reveille.bubbletea@gmail.com` (grader test account)

**SCRUM-16 — Portal Hub**

- **SCRUM-57 — Test Portal Hub**
  - Status: [ ] To Do
  - Priority: High
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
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

**SCRUM-44 — Written Materials**

- **SCRUM-45 — Schedule the next meeting**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Scheduled on a day after the day the backlog was set
    - Falls on a different day than the previous meeting(s)
    - 15 minutes or less; time works for most members

- **SCRUM-46 — Write meeting agenda as a bulleted list**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria:
    - Agenda is written as a bulleted list, not paragraph form
    - Covers each member's status/blockers heading into the meeting

### Done by Meeting 1

_None yet._

### Done by Meeting 2

_None yet._

### Done by Meeting 3

_None yet._

---

## DENISE

### Backlog

**SCRUM-32 — Project Setup**

- **SCRUM-40 — User story planning**
  - Status: [~] In Progress
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

- **SCRUM-42 — Task Assigning**
  - Status: [~] In Progress
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

**SCRUM-44 — Written Materials**

- **SCRUM-47 — Take attendance + write minutes (paragraph form)**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

- **SCRUM-48 — Fill in task assignment table (bordered)**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

- **SCRUM-49 — Mark "Previous meeting minutes: N/A, first meeting"**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

- **SCRUM-51 — Paste agenda, minutes, and table into Sprint Materials Template**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

### Done by Meeting 1

**SCRUM-32 — Project Setup**

- **SCRUM-40 — User story planning (finish Scrum board)**
  - Status: [~] In Progress
  - Priority: Medium
  - Collaborator: Elisa
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

- **SCRUM-42 — Task Assigning (assign subtasks to everyone)**
  - Status: [~] In Progress
  - Priority: Medium
  - Collaborator: Elisa
  - Dependencies: SCRUM-40
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

**SCRUM-23 — Deployment**

- **SCRUM-52 — Make Base Program Outline**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD

- **SCRUM-53 — Deploy Base Website on Render**
  - Status: [x] Done
  - Priority: Highest
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD

### Done by Meeting 2

**SCRUM-16 — Portal Hub**

- **SCRUM-55 — Base Portal Hub Deployed**
  - Status: [x] Done
  - Priority: High
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD

- **SCRUM-56 — UI Polishing**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-55
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  
### Done by Meeting 3

_None yet._

---

## WILL

### Backlog

**SCRUM-29 — Cashier Display**
  - Status: [ ] To Do (0/2 subtasks done)
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Description: Behind-the-counter employee screen for taking customer orders; simplified version of the Project 2 cashier interface. Experienced power user, touch input, private screen behind the counter.
  - Acceptance criteria:
    - Users can submit orders
    - Screen represents the real-world cashier/behind-the-counter view
    - Every submitted order directly affects sales reporting and inventory in the database

- **SCRUM-62 — Add Editing Items in Current Order**
  - Status: [ ] Idea
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

- **SCRUM-63 — Cashier Frontend Styling**
  - Status: [ ] Idea
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

### Done by Meeting 1

_None yet._

### Done by Meeting 2

_None yet._

### Done by Meeting 3

_None yet._

---

## ANDY

### Backlog

**SCRUM-44 — Written Materials**

- **SCRUM-50 — Everyone updates their Jira statuses and logs time spent**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Acceptance criteria: TBD

### Done by Meeting 1

_None yet._

### Done by Meeting 2

_None yet._

### Done by Meeting 3

_None yet._

---

## ALAN

### Backlog

**SCRUM-30 — Manager Display**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: TBD
  - Story points: TBD
  - Est. time / Actual time: TBD / TBD
  - Description: Office-use dashboard for sales reporting and inventory management; simplified version of the Project 2 manager interface. Familiar end user, keyboard-and-mouse input, private regular screen in an office setting.
  - Acceptance criteria:
    - Users can view, add, and update menu items and prices
    - Users can view and create multiple day-to-day reports
    - At least one report is presented as a visualization
    - Not broken into subtasks on the board yet — split out once UI scope is clearer

### Done by Meeting 1

_None yet._

### Done by Meeting 2

_None yet._

### Done by Meeting 3

_None yet._

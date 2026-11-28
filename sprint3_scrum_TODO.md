# Sprint 3 — Task TODO (Part 1)

Due: Nov 30, 2026

> **How to use this doc:** All new scrum features and subtasks go into a person's **Backlog** first. Once a task is finished, move it — don't copy it — out of Backlog and into the **Done by Meeting #** section for whichever meeting it was done by, so each task only appears in one place at a time. Add acceptance criteria as necessary. This document exists to track work completed over time — timelines, a description of the work done, and acceptance criteria for each item.

## Story Point Totals

| Person | Story Points |
| --- | --- |
| Elisa | 20 |
| Denise | 16 |
| Will | 14 |
| Andy | 13 |
| Alan | 9 |
| **Total** | **72** |

---

## ELISA

### Backlog

**SCRUM-21 — API: AI Chatbot**

- **SCRUM-148 — Drink Recommendation Testing**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-145, SCRUM-147
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Tested that asking the chatbot for a drink recommendation (e.g. "something sweet and cold") returns a relevant, real menu item
    - Any bugs found are filed as GitHub issues

**SCRUM-141 — PR Reviews**

- **SCRUM-167 — Loyalty Program PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-159, SCRUM-160, SCRUM-161, SCRUM-162, SCRUM-163
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the Loyalty Program subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-142 — Written Materials**

- **SCRUM-173 — Meeting 3 Materials**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-172
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Meeting 3's agenda, minutes, and task assignment table are written up in `sprint3_materials_template.md`

- **SCRUM-179 — Meeting 4 Materials**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-173
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Meeting 4's agenda, minutes, and task assignment table are written up in `sprint3_materials_template.md`

- **SCRUM-177 — Burndown Charts**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Sprint burndown chart (ideal + actual, remaining story points, at least 5 data points) generated and pasted in
    - Product burndown chart (ideal + actual) generated and pasted in
  - Note: held for the final meeting of the sprint — needs the fullest possible data series.

### Done by Meeting 1

- **SCRUM-143 — Acquire AI API Credentials**
  - Status: [x] Done
  - Priority: High
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - API key for a real external AI API (e.g. OpenAI, Anthropic, or similar) is obtained
    - Credentials stored in `.env` (not committed) and documented in `.env.example`

- **SCRUM-171 — Meeting 1 Materials**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Meeting 1's agenda, minutes, and task assignment table are written up in `sprint3_materials_template.md`

- **SCRUM-180 — Sprint 3 TODO in Repo**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - `sprint3_scrum_TODO.md` created and populated with the per-person task breakdown
    - `sprint3_materials_template.md` created and populated as the sprint's written-materials scaffold

### Done by Meeting 2

**SCRUM-21 — API: AI Chatbot**

- **SCRUM-145 — Chatbot Endpoint / AI API Integration**
  - Status: [x] Done
  - Priority: High
  - Dependencies: SCRUM-143
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - A real external AI API (e.g. OpenAI, Anthropic, or similar) is called from a server route (e.g. `POST /chatbot`) to answer customer questions
    - API key stored in `.env` (not committed) and documented in `.env.example`
    - Chatbot UI is reachable from the kiosk/site and sends/receives messages from the route

**SCRUM-142 — Written Materials**

- **SCRUM-172 — Meeting 2 Materials**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-171
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Meeting 2's agenda, minutes, and task assignment table are written up in `sprint3_materials_template.md`

### Done by Meeting 3

**SCRUM-21 — API: AI Chatbot**

- **SCRUM-146 — Chatbot Rate Limiting**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-145
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - `POST /chatbot` is rate-limited per user/session to stay under the external API's usage limits
    - A clear message is shown to the customer if they're rate-limited, without crashing the page

- **SCRUM-147 — Menu / Shop Info Integration**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-145
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Chatbot has access to current menu data and basic shop info (hours, location) so it can answer boba-related questions accurately
    - Chatbot doesn't hallucinate menu items that don't exist

- **SCRUM-149 — Customer Help via Chatbot**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-145
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Chatbot can answer general customer-help questions (e.g. order status, how to redeem loyalty points, allergen info) in addition to menu questions
    - Falls back gracefully (clear message, no crash) when it doesn't know the answer

### Done by Meeting 4

_None yet._

---

## DENISE

### Backlog

**SCRUM-141 — PR Reviews**

- **SCRUM-168 — AI Chatbot PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-145, SCRUM-146, SCRUM-147, SCRUM-148, SCRUM-149
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the AI Chatbot subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-142 — Written Materials**

- **SCRUM-175 — Product Backlog**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Product backlog table (id, description, priority, dependencies, story points, status) is current as of the end of the sprint
    - Pasted into `sprint3_materials_template.md`'s Product Backlog section as a real table, not a screenshot
  - Note: held for the final meeting of the sprint — needs the sprint's final state.

- **SCRUM-176 — Sprint Backlog**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-175
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Sprint backlog table (story points, assignee, actual time spent, status) is current as of the end of the sprint
    - Includes the per-member completed-story-points summary table
    - Pasted into `sprint3_materials_template.md`'s Sprint Backlog section as a real table, not a screenshot
  - Note: held for the final meeting of the sprint — needs the sprint's final state.

### Done by Meeting 1

**SCRUM-21 — API: AI Chatbot**

- **SCRUM-144 — Add API Credentials to Render**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-143
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - AI API key is set in Render's Environment tab with production values
    - Production deployment can successfully call the AI API

### Done by Meeting 2

**SCRUM-91 — Loyalty Program**

- **SCRUM-159 — Connect with Google OAuth**
  - Status: [x] Done
  - Priority: High
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Loyalty account is tied to the customer's existing Google-authenticated identity (no separate loyalty login)
    - Signing in with Google reliably loads that customer's existing loyalty data

- **SCRUM-160 — Loyalty Points System Design**
  - Status: [x] Done
  - Priority: High
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Points-earning rule is decided and documented (e.g. $1 spent = X points) and implemented on order submission
    - Points balance is visible to the signed-in customer

- **SCRUM-161 — Loyalty Points Redemption**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-160
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Customer can redeem accumulated points for a reward (e.g. a discount or free item) at checkout
    - Redeemed points are deducted from the balance and can't be redeemed twice

- **SCRUM-162 — Loyalty Gamification**
  - Status: [x] Done
  - Priority: Low
  - Dependencies: SCRUM-160
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Some gamified element is added on top of raw points (e.g. tiers/badges/streaks) to encourage repeat visits
    - Clearly explained to the customer, not just a hidden backend number

- **SCRUM-163 — Loyalty Program Styling**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-159, SCRUM-160
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Loyalty screens/widgets are styled consistently with the rest of the site
    - Points balance and redemption are easy to find, not buried

### Done by Meeting 3

_None yet._

### Done by Meeting 4

_None yet._

---

## WILL

### Backlog

**SCRUM-140 — Pending Orders Display**

- **SCRUM-166 — Pending Orders Display Styling**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-164
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Display is legible at a glance from a distance (public-facing, not handheld)
    - Visual style is consistent with the rest of the site

**SCRUM-141 — PR Reviews**

- **SCRUM-169 — Accessibility PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-150, SCRUM-151, SCRUM-152, SCRUM-153, SCRUM-154, SCRUM-155, SCRUM-156, SCRUM-157
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the Accessibility subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

**SCRUM-142 — Written Materials**

- **SCRUM-178 — Sprint Test Plan**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Testing approach and acceptance criteria for each Sprint 3 backlog item are written up
    - Pasted into `sprint3_materials_template.md`'s Sprint Test Plan section
  - Note: held for the final meeting of the sprint.

### Done by Meeting 1

**SCRUM-140 — Pending Orders Display**

- **SCRUM-164 — Pending Orders Queue Display**
  - Status: [x] Done
  - Priority: High
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - Customer-facing screen shows all pending orders and where each is in the queue
    - Updates without a manual page refresh as orders move through the queue

### Done by Meeting 2

**SCRUM-140 — Pending Orders Display**

- **SCRUM-165 — Order Number + Completion Notice**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-164
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Each order shows its order number and item description while pending
    - When an order is marked complete (Kitchen Display), it's clearly flagged as ready on this display

- **SCRUM-185 — Pending Orders Auto-Scroll**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-164
  - Story points: 3
  - Est. time / Actual time: 1.5h / 1.5h
  - Acceptance criteria:
    - When the queue is longer than the screen, the display scrolls through every pending order on its own
    - The page title and Portal link stay visible throughout the scroll

**SCRUM-22 — Accessibility Features**

- **SCRUM-151 — High Contrast Mode**
  - Status: [x] Done
  - Priority: High
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / 1h
  - Acceptance criteria:
    - Customer can toggle a high-contrast theme on the ordering screens
    - Contrast ratio meets WCAG AA at minimum for text and interactive elements

### Done by Meeting 3

_None yet._

### Done by Meeting 4

_None yet._

---

## ANDY

### Backlog

**SCRUM-21 — API: AI Chatbot**

- **SCRUM-186 — AI Chatbot Testing**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-145, SCRUM-146, SCRUM-147, SCRUM-148, SCRUM-149
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Chatbot tested end-to-end from the kiosk (menu questions, recommendations, rate limiting) with no crashes
    - Any bugs found are filed as GitHub issues

**SCRUM-187 — Bug Fixes**

- **SCRUM-188 — Fix Weather API**
  - Status: [ ] To Do
  - Priority: High
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Weather display calls the real Open-Meteo provider again instead of the hardcoded placeholder value currently in `WeatherService.fetchCurrent()`
    - Falls back gracefully (clear message, no crash) if the provider call fails
  - Note: must be completed by Meeting 3.

**SCRUM-141 — PR Reviews**

- **SCRUM-170 — Pending Orders Display PR Review**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: SCRUM-164, SCRUM-165, SCRUM-166
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - PR reviewed against the Pending Orders Display subtasks' acceptance criteria
    - Comments/change requests left, or PR approved and merged

- **SCRUM-183 — E2E Testing**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Full end-to-end ordering flow (menu browsing through order completion) is tested across the kiosk/site
    - Any bugs found are filed as GitHub issues

### Done by Meeting 1

_None yet._

### Done by Meeting 2

**SCRUM-22 — Accessibility Features**

- **SCRUM-150 — Shift-Tab Navigation**
  - Status: [x] Done
  - Priority: High
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Shift-Tab reverses focus order through interactive elements (kiosk, cashier, etc.) the same way Tab moves forward
    - Focus order is logical, not just DOM order, on the main ordering screens

- **SCRUM-152 — Zoom / Text & Ordering Enlargement**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 2
  - Est. time / Actual time: 1h / TBD
  - Acceptance criteria:
    - Customer can zoom/enlarge text and ordering controls without breaking the layout
    - Enlarged state persists while navigating between ordering screens

### Done by Meeting 3

**SCRUM-22 — Accessibility Features**

- **SCRUM-155 — Test High Contrast Mode**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-151
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - High contrast toggle verified across the main ordering flow, including contrast ratio spot-checks
    - Any bugs found are filed as GitHub issues

- **SCRUM-157 — Test Audio Description of Text**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-153
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Audio description verified across the main ordering flow (menu items, prices, buttons)
    - Any bugs found are filed as GitHub issues

- **SCRUM-158 — Run Accessibility Checker**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-150, SCRUM-151, SCRUM-152, SCRUM-153
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - An automated accessibility checker/audit tool (e.g. Lighthouse, axe) is run against the main ordering screens
    - Flagged issues are reviewed and filed as GitHub issues or fixed directly
  - Note: Andy owns the Accessibility epic overall; Alan is picking up a subset of the subtasks. Andy and Alan test each other's features (fresh eyes), rather than their own.

### Done by Meeting 4

_None yet._

---

## ALAN

### Backlog

**SCRUM-187 — Bug Fixes**

- **SCRUM-189 — Fix Restock Feature**
  - Status: [ ] To Do
  - Priority: High
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Manager Dashboard's Restock report accurately reflects which inventory items are below their minimum stock and by how much
    - Any bugs found in the restock report/UI are fixed and verified against real inventory data
  - Note: must be completed by Meeting 3.

**SCRUM-142 — Written Materials**

- **SCRUM-174 — Retrospective Summary**
  - Status: [ ] To Do
  - Priority: Medium
  - Dependencies: None
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - ~250-word retrospective covering what went right/wrong, process/backlog changes, and whether sprint goals were met
    - Pasted into `sprint3_materials_template.md`'s Retrospective Summary section
  - Note: held for the final meeting of the sprint.

### Done by Meeting 1

_None yet._

### Done by Meeting 2

**SCRUM-22 — Accessibility Features**

- **SCRUM-153 — Audio Description of Text**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: None
  - Story points: 3
  - Est. time / Actual time: 1.5h / TBD
  - Acceptance criteria:
    - Key on-screen text (menu items, prices, buttons) can be read aloud via audio description/screen-reader support
    - Doesn't require a separate app/device — works from the ordering screen itself

- **SCRUM-156 — Test Zoom / Text & Ordering Enlargement**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-152
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Zoom/enlargement verified across the main ordering flow without breaking layout
    - Any bugs found are filed as GitHub issues

### Done by Meeting 3

**SCRUM-22 — Accessibility Features**

- **SCRUM-154 — Test Shift-Tab Navigation**
  - Status: [x] Done
  - Priority: Medium
  - Dependencies: SCRUM-150
  - Story points: 1
  - Est. time / Actual time: 0.5h / TBD
  - Acceptance criteria:
    - Shift-Tab reverse focus order verified across the main ordering flow
    - Any bugs found are filed as GitHub issues
  - Note: Andy and Alan test each other's features (fresh eyes), rather than their own.

### Done by Meeting 4

_None yet._

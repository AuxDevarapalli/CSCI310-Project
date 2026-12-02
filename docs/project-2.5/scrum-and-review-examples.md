# Daily scrum and sprint review: what to include, with one example of each

The examples below show the **format only**. Every value in them is made up. Replace them with
what actually happened in your meetings, then put them in `sprint-report.md` (sections 4 and 5)
and run `python3 build.py`.

## What every daily scrum must include (handout section 4, 6 points each, at least 5)

1. **Who attended.**
2. **Start time and end time.**
3. **Location.** A room or "Discord voice channel" both work.
4. **One sentence per team member** for each question:
   1. What did I do since the last meeting that helped the team meet the sprint goal?
   2. What will I do today to help the team meet the sprint goal?
   3. Do I see any impediment that stops the team from meeting the sprint goal?

Our report also asks for **remaining work** (hours left on the unfinished tasks in section 3.2).
It isn't required by the handout, but the burn-down chart is drawn from it, and the lectures list
burn-down and velocity.

## What the sprint review must include (handout section 5, 10 points)

1. **Start time, end time, location, attendees.**
2. **Meeting summary**, answering:
   1. What has been done?
   2. What was planned but wasn't completed, and why?
   3. What went well during the sprint?
   4. What could be improved going forward? Write these as process improvement actions.

---

## EXAMPLE daily scrum (made-up values, format only)

```markdown
## Daily Scrum 2

* **Date and time:** Tue Dec 1, 8:00–8:12 PM
* **Location:** Discord voice channel
* **Attendees:** Member A, Member B, Member C, Member D, Member E
* **Remaining work after this scrum:** 24 hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Member A | Finished the Balances "Remind" button and the reminders inbox (T4–T6). | Start receipt photos on the expense form (T10). | None. |
| Member B | Reviewed the reminder security rules and their tests (T3). | Publish the new rules to the Firebase project (T18). | Needs owner access to the Firebase console. |
| Member C | Set up two Android emulators for the end-to-end check. | Run demo rows 17–18 with Alice and Bob (T19). | Waiting for the rules to be published. |
| Member D | Read the demo video script and planned the recording. | Record a first take of the reminders part (T20). | None. |
| Member E | Filled in Daily Scrum 1 in the sprint report. | Assign owners for T17–T21 in section 3.2 (T21). | None. |
```

## EXAMPLE sprint review (made-up values, format only)

```markdown
* **Date and time:** Thu Dec 3, 4:00–4:30 PM
* **Location:** Leavey Library, group study room
* **Attendees:** Member A, Member B, Member C, Member D, Member E

## 5.1 What has been done
(Keep the items from the report that you confirmed in the meeting; delete anything not done.)

## 5.2 What was planned but not completed, and why
* Push notifications (PB-8) were never selected: they need the paid Firebase Blaze plan.
* Nothing selected for the sprint was left unfinished.

## 5.3 What went well during the sprint
* Picking the TA's two reference features on day one meant no time was lost choosing a feature.
* Writing the database rules tests first caught a permission bug before anyone tried the app.
* Short stand-ups on Discord made it easy for everyone to attend.

## 5.4 What could be improved going forward (process improvement actions)
* Publish rule changes as soon as they are merged. The demo was blocked for half a day by
  rules that weren't published yet. (Owner: Member B)
* Test on an emulator earlier in the sprint, not only at the end. (Owner: Member C)
* Estimate the documentation tasks too. They took longer than the 2 hours we planned.

**Velocity:** 30 of 30 planned story points completed.
```

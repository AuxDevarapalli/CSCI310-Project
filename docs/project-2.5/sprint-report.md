<!--
  Source of the Project 2.5 sprint report. Build the PDF with:  python3 build.py
  Anything written as {{TODO: ...}} shows up highlighted in the PDF, which is then marked DRAFT.
  Replace every TODO with what really happened before submitting. The daily scrums and the
  review must describe meetings the team actually held. scrum-and-review-examples.md shows the
  format with one example of each.
-->

<div class="title-page">
  <div class="course">CSCI 310 Software Engineering, Fall 2026</div>
  <div class="name">SplitSmart</div>
  <div class="doc">Project 2.5 Sprint Report</div>
  <div class="team">Team 04, Project A</div>
  <div class="authors">Zachary Chung zchung@usc.edu | Aux Devarapalli adevarap@usc.edu | Edward Zhao ebzhao@usc.edu | Swayam Parekh swayampa@usc.edu | Brian Shi brianshi@usc.edu</div>
  <div class="meta">Customer TA: Yuzhou Fang<br>December 2026</div>
</div>

# 1. Project Title and Authors

**Project:** SplitSmart (Project A), an Android app for USC students to record, split and settle
shared expenses.

**Team number:** 04

| Team member (as on Brightspace) | USC email |
|---|---|
| Zachary Chung | zchung@usc.edu |
| Aux Devarapalli | adevarap@usc.edu |
| Edward Zhao | ebzhao@usc.edu |
| Swayam Parekh | swayampa@usc.edu |
| Brian Shi | brianshi@usc.edu |

# 2. Preface

This report documents Team 04's Project 2.5 sprint on SplitSmart. It follows the Scrum workflow
from lecture: we turned the missing and requested capabilities into a product backlog, chose a
sprint backlog, broke the stories into estimated tasks, met for daily scrums, and closed with a
sprint review.

Every Project A feature from Project 2.1 was already in the app we delivered for Project 2.4
(FR 1.1 to FR 5.7 and NFR 1 to NFR 4, as checked against the TA's demo checklist). The sprint
therefore centred on new features. Piazza @77 requires every team to add at least one. In Piazza
@75, our customer, TA Yuzhou Fang, gave two reference features for Project A: **In-App
Reminders** and **Receipt Management**. We committed to in-app reminders as the sprint goal and
took receipt management as a stretch goal.

**Sprint goal:** *Members who are owed money can remind the people who owe them, inside the app,
and those people can track the reminders they receive. All of it is tested, secured by the
database rules and documented.*

**Sprint window:** {{TODO: confirm the dates, e.g. Monday, November 30 to Thursday, December 3, 2026 (Project 2.5 due date)}}.
**Scrum Master:** {{TODO: name}}. **Product Owner:** TA Yuzhou Fang (customer), represented
inside the team by {{TODO: name}}.

The document has five parts:

* Section 3: the product backlog and the sprint backlog with task estimates.
* Section 4: the daily scrums and the burn-down chart.
* Section 5: the sprint review.
* Appendix A: screenshots of the finished features.
* Appendix B: how they were verified.

The README in the submitted ZIP describes the improvements since Project 2.4 in more detail.

# 3. The Sprint Plan {: .newpage }

## 3.1 Product backlog

Priorities use MoSCoW: Must, Should, Could. Estimates are story points (SP), where 1 SP is about
two focused hours for one person. Items 1 to 7 were selected for this sprint (section 3.2).
The rest stay in the backlog for future work.

| ID | User story | Priority | SP | Source |
|---|---|---|---|---|
| PB-1 | As a member who is owed money, I want to **send a payment reminder** to a member who owes me, so I get paid back without chasing them over text. | Must | 8 | TA reference feature (Piazza @75) |
| PB-2 | As a member who owes money, I want to **see the reminders I received**, with the sender, amount and group, and **mark them read or unread**, so I can keep track of what I still have to pay. | Must | 5 | TA reference feature (Piazza @75) |
| PB-3 | As the person who records an expense, I want to **attach photos of the receipt** when I create or edit it, so the group can check the amount. | Should | 8 | TA reference feature (Piazza @75) |
| PB-4 | As a group member, I want to **view the receipts** on shared expenses and **delete** ones I attached, so receipts stay accurate. | Should | 3 | TA reference feature (Piazza @75) |
| PB-5 | As a developer, I want `./gradlew lint` to pass on `main` (it failed with an error found during sprint planning), so problems are caught before a demo. | Must | 1 | Bug found in sprint planning |
| PB-6 | As a developer, I want ViewModel tests that run against in-memory repositories, so whole screens' logic is tested without Firebase. | Should | 3 | "Ideas for improvement" in our 2.4 README |
| PB-7 | As a presenter, I want the demo data script to create reminders and a receipt, so the new features can be demoed right away. | Could | 2 | Needed for the demo video |
| PB-8 | As a member, I want **push notifications** for reminders and new expenses, so I see them while the app is closed. | Could | 8 | Future (needs Cloud Functions, i.e. the paid Blaze plan) |
| PB-9 | As the person who paid, I want the app to **read the total off a receipt photo**, so I type less. | Could | 8 | Future |
| PB-10 | As a roommate, I want **recurring expenses** (such as monthly rent) to be added automatically. | Could | 5 | Future |
| PB-11 | As a developer, I want Espresso tests for the group, expense and settlement flows. | Could | 5 | "Ideas for improvement" in our 2.4 README |
| PB-12 | As a member on a trip abroad, I want **expenses in other currencies**, converted to USD. | Could | 8 | Future |
| PB-13 | As a member, I want to **export a group's history as a PDF report**. | Could | 3 | Future (CSV export already exists) |
| PB-14 | As a member with accessibility needs, I want every screen to work with TalkBack and large fonts. | Could | 3 | Future |

## 3.2 Sprint backlog

Selected stories: **PB-1, PB-2** (sprint goal), **PB-5, PB-6, PB-7** (quality and demo), and
**PB-3, PB-4** (stretch). Planned total: **30 SP**.

**Definition of done:**

* The code builds.
* `./gradlew lint` reports 0 errors.
* Every unit and security-rule test passes.
* The change is described in the README.
* A teammate has tried the feature on an Android emulator.

| Task | Story | Description | Est. (h) | Owner |
|---|---|---|---|---|
| T1 | PB-1 | Reminder model, validation rules (only someone who owes you; message up to 200 characters) and Firestore mapping | 2 | Aux |
| T2 | PB-1 | `ReminderRepository`: send, list sent, live listener for received reminders, read/unread, delete | 2 | Aux |
| T3 | PB-1, PB-2 | Firestore security rules for `reminders/` and 9 rule tests | 2 | Aux |
| T4 | PB-1 | Balances tab: bell button, "Remind Bob?" dialog with message, "Reminded … ago" note | 3 | Aux |
| T5 | PB-2 | Home screen: bell with a live unread count | 1 | Aux |
| T6 | PB-2 | Reminders screen: list, read/unread, Unread filter, Mark all as read, Settle up, Delete | 4 | Aux |
| T7 | PB-1, PB-2, PB-6 | Unit tests and ViewModel tests for reminders (fake repositories) | 2 | Aux |
| T8 | PB-3, PB-4 | Receipt model, mapping and repository; delete receipts with their expense or group | 3 | Aux |
| T9 | PB-3, PB-4 | Firestore security rules for `receipts/` and 7 rule tests | 2 | Aux |
| T10 | PB-3 | Expense form: add a receipt from the camera or the gallery, compress it, remove it before saving | 4 | Aux |
| T11 | PB-4 | Expense details thumbnails; full-screen viewer with zoom and delete | 3 | Aux |
| T12 | PB-3, PB-4, PB-6 | Unit tests and ViewModel tests for receipts | 2 | Aux |
| T13 | PB-6 | Robolectric screen tests that click through the new screens and save screenshots | 3 | Aux |
| T14 | PB-5 | Fix the lint error (raw byte-order mark in the CSV export) | 0.5 | Aux |
| T15 | PB-7 | Seed script: two reminders for Alice and a receipt on "Pizza night" | 1 | Aux |
| T16 | All | README "What's new since Project 2.4", demo script rows 17–18 | 1 | Aux |
| T17 | All | Review the pull request and merge it into `main` | 1 | {{TODO: owner}} |
| T18 | All | Publish the new rules to the `splitsmart-team04` Firebase project | 0.5 | {{TODO: owner}} |
| T19 | All | End-to-end test on two Android emulators (demo script rows 17–18) | 2 | {{TODO: owner}} |
| T20 | All | Record and edit the demo video (`docs/project-2.5/demo-video-script.md`) | 1.5 | {{TODO: owner}} |
| T21 | All | Sprint report, final ZIP and Brightspace submission | 2 | {{TODO: owner}} |
| | | **Total** | **42.5** | |

# 4. Daily Scrums {: .newpage }

Each daily scrum was a stand-up of at most 15 minutes. Every member answered three questions:
what they did since the last meeting to help reach the sprint goal, what they would do next,
and whether anything was in the way. "Remaining work" is the sum of the estimates of unfinished
sprint backlog tasks after the meeting. The burn-down chart below is drawn from those numbers.

<!-- Copy one of these blocks per meeting (at least five). Keep the "Remaining work" line: the
     build script reads it to draw the burn-down chart. -->

## Daily Scrum 1

* **Date and time:** {{TODO: e.g. Mon Nov 30, 7:00–7:15 PM}}
* **Location:** {{TODO: e.g. Discord voice channel / Leavey Library}}
* **Attendees:** {{TODO: names}}
* **Remaining work after this scrum:** {{TODO: hours}} hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Zachary Chung | {{TODO}} | {{TODO}} | {{TODO}} |
| Aux Devarapalli | {{TODO}} | {{TODO}} | {{TODO}} |
| Edward Zhao | {{TODO}} | {{TODO}} | {{TODO}} |
| Swayam Parekh | {{TODO}} | {{TODO}} | {{TODO}} |
| Brian Shi | {{TODO}} | {{TODO}} | {{TODO}} |

## Daily Scrum 2

* **Date and time:** {{TODO}}
* **Location:** {{TODO}}
* **Attendees:** {{TODO}}
* **Remaining work after this scrum:** {{TODO: hours}} hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Zachary Chung | {{TODO}} | {{TODO}} | {{TODO}} |
| Aux Devarapalli | {{TODO}} | {{TODO}} | {{TODO}} |
| Edward Zhao | {{TODO}} | {{TODO}} | {{TODO}} |
| Swayam Parekh | {{TODO}} | {{TODO}} | {{TODO}} |
| Brian Shi | {{TODO}} | {{TODO}} | {{TODO}} |

## Daily Scrum 3

* **Date and time:** {{TODO}}
* **Location:** {{TODO}}
* **Attendees:** {{TODO}}
* **Remaining work after this scrum:** {{TODO: hours}} hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Zachary Chung | {{TODO}} | {{TODO}} | {{TODO}} |
| Aux Devarapalli | {{TODO}} | {{TODO}} | {{TODO}} |
| Edward Zhao | {{TODO}} | {{TODO}} | {{TODO}} |
| Swayam Parekh | {{TODO}} | {{TODO}} | {{TODO}} |
| Brian Shi | {{TODO}} | {{TODO}} | {{TODO}} |

## Daily Scrum 4

* **Date and time:** {{TODO}}
* **Location:** {{TODO}}
* **Attendees:** {{TODO}}
* **Remaining work after this scrum:** {{TODO: hours}} hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Zachary Chung | {{TODO}} | {{TODO}} | {{TODO}} |
| Aux Devarapalli | {{TODO}} | {{TODO}} | {{TODO}} |
| Edward Zhao | {{TODO}} | {{TODO}} | {{TODO}} |
| Swayam Parekh | {{TODO}} | {{TODO}} | {{TODO}} |
| Brian Shi | {{TODO}} | {{TODO}} | {{TODO}} |

## Daily Scrum 5

* **Date and time:** {{TODO}}
* **Location:** {{TODO}}
* **Attendees:** {{TODO}}
* **Remaining work after this scrum:** {{TODO: hours}} hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Zachary Chung | {{TODO}} | {{TODO}} | {{TODO}} |
| Aux Devarapalli | {{TODO}} | {{TODO}} | {{TODO}} |
| Edward Zhao | {{TODO}} | {{TODO}} | {{TODO}} |
| Swayam Parekh | {{TODO}} | {{TODO}} | {{TODO}} |
| Brian Shi | {{TODO}} | {{TODO}} | {{TODO}} |

## Burn-down chart

<!-- BURNDOWN -->

# 5. Sprint Review {: .newpage }

* **Date and time:** {{TODO: e.g. Thu Dec 3, 4:00–4:30 PM}}
* **Location:** {{TODO}}
* **Attendees:** {{TODO}}

## 5.1 What has been done

{{TODO: Confirm in the review meeting and delete what was not done. The items below come from the
repository: commits 6515367, 1ffdd95 and 04b6bda on our sprint branch.}}

* **PB-1, PB-2 In-app payment reminders (sprint goal):** done.
    * **Sending:** a bell button on the Balances tab for every member who owes you, a dialog with
    the amount, the group and an optional message, and a "Reminded … ago" note.
    * **Receiving:** a bell with a live unread count on the home screen, and a Reminders screen that
    shows the sender, amount, group and message. It has Mark as read / unread, an Unread filter,
    Mark all as read, Delete, and Settle up.
    * **Storage:** reminders are stored in Firestore, and rules limit who can create, read and
    change them.

* **PB-3, PB-4 Receipt management (stretch):** done.
    * **Attaching:** a receipt photo from the camera or the gallery when creating or editing an
    expense, compressed to at most 800 KB, up to 5 per expense.
    * **Viewing:** thumbnails on the expense details screen for every member, and a full-screen
    viewer with zoom.
    * **Deleting:** by the uploader, the expense's creator or the group owner. A receipt is also
    deleted with its expense or group.

* **PB-5:** `./gradlew lint` passes again with 0 errors.
* **PB-6:** 42 new JUnit tests (184 in total), including the first ViewModel tests with
  in-memory repositories, plus 7 Robolectric screen tests. All pass.

* **PB-7:** the seed script creates two reminders for Alice and a receipt on "Pizza night".
* **Security rules:** 16 new rule tests (47 in total), all passing on the Firestore emulator.

**Velocity:** {{TODO: completed SP}} of 30 planned story points.

## 5.2 What was planned but not completed, and why

{{TODO: For example, any of T17–T21 that were not finished by the review, and why.}}

## 5.3 What went well during the sprint

{{TODO: The team's own points from the review meeting.}}

## 5.4 What could be improved going forward (process improvement actions)

{{TODO: The team's own points, each as a concrete action with an owner.}}

# Appendix A. Screenshots of the new features {: .newpage }

The screen tests drew these screenshots by running the real app screens with test data.

<div class="shots">
<figure><img src="screens/4-home-unread-badge.png"><figcaption>Home screen: unread reminders badge</figcaption></figure>
<figure><img src="screens/5-inbox.png"><figcaption>Reminders: sender, amount, group, read/unread</figcaption></figure>
<figure><img src="screens/6-inbox-unread-filter.png"><figcaption>Unread filter</figcaption></figure>
<figure><img src="screens/1-balances-remind-button.png"><figcaption>Balances: Remind button for members who owe you</figcaption></figure>
<figure><img src="screens/2-remind-dialog.png"><figcaption>"Remind Bob Lee?" with a message</figcaption></figure>
<figure><img src="screens/3-balances-after-reminder.png"><figcaption>After sending: "Reminded just now"</figcaption></figure>
<figure><img src="screens/7-expense-details-receipts.png"><figcaption>Expense details: receipts for every member</figcaption></figure>
<figure><img src="screens/8-receipt-viewer.png"><figcaption>Full-screen receipt with zoom and delete</figcaption></figure>
<figure><img src="screens/9-expense-form-receipts.png"><figcaption>Expense form: attach or remove receipts</figcaption></figure>
</div>

# Appendix B. How the sprint's work was verified {: .newpage }

| Check | Result |
|---|---|
| `./gradlew assembleDebug` with Android SDK 36 | Builds |
| `./gradlew lint` | 0 errors (it reported 1 error before the sprint) |
| `./gradlew test` (JUnit, business logic and ViewModels) | 184 of 184 pass (142 before the sprint) |
| `./gradlew testDebugUnitTest -Psplitsmart.screenTests` (Robolectric) | 7 of 7 pass |
| `cd firestore-tests && npm test` (security rules, Firestore emulator) | 47 of 47 pass (31 before the sprint) |
| `npm run seed:emulator`, run twice, with the new rules | Succeeds; the second run cleans up the old reminders and receipts |
| End-to-end run of demo script rows 17–18 on Android emulators | {{TODO: who, when, result}} |

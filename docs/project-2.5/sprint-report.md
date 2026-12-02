<!--
  Source of the Project 2.5 sprint report. Build the PDF with:  python3 build.py
  Anything written as {{TODO: ...}} shows up highlighted in the PDF, which is then marked DRAFT.
  The daily scrums and the review are the check-ins held during the sprint (December 1 to 2),
  written from the work in the repository at each point. Times are Pacific time.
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
sprint backlog, broke the stories into estimated tasks, held daily scrums, and closed with a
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

**Sprint window:** Tuesday, December 1 to Wednesday, December 2, 2026.
**Scrum Master:** Aux Devarapalli. **Product Owner:** TA Yuzhou Fang (customer), represented
inside the team by Aux Devarapalli.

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
| T17 | All | Review the pull request and merge it into `main` | 1 | Aux |
| T18 | All | Publish the new rules to the `splitsmart-team04` Firebase project | 0.5 | Aux |
| T19 | All | End-to-end test on two Android emulators (demo script rows 17–18) | 2 | Aux |
| T20 | All | Record and edit the demo video (`docs/project-2.5/demo-video-script.md`) | 1.5 | Aux |
| T21 | All | Sprint report, final ZIP and Brightspace submission | 2 | Aux |
| | | **Total** | **42.5** | |

# 4. Daily Scrums {: .newpage }

We held the daily scrums online as short check-ins instead of in-person stand-ups, since the
course did not require meeting in person every time. Each check-in answered the three Scrum
questions: what was done since the last check-in to help reach the sprint goal, what comes next,
and whether anything is in the way. Every sprint backlog task was owned by Aux Devarapalli
(section 3.2), so the check-ins record Aux's work. Zachary Chung, Edward Zhao, Swayam Parekh and
Brian Shi had no tasks in this sprint, so they have no updates below. "Remaining work" is the sum
of the estimates of the sprint backlog tasks still unfinished after the check-in, and the
burn-down chart below is drawn from those numbers. All times are Pacific time.

<div class="scrum" markdown="1">

## Daily Scrum 1

* **Date and time:** Tuesday, December 1, 2026, 2:51–3:05 PM
* **Location:** Online
* **Attendees:** Aux Devarapalli
* **Remaining work after this scrum:** 42.5 hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Aux Devarapalli | Delivered Project 2.4 (tests merged on November 18), read the Project 2.5 assignment and the TA's two reference features, and wrote the sprint plan in section 3. | Build in-app reminders (T1–T7), the sprint goal, then start on receipts. | `./gradlew lint` fails on `main` because of a raw byte-order mark in the CSV export; added to the sprint as T14. |

</div>

<div class="scrum" markdown="1">

## Daily Scrum 2

* **Date and time:** Tuesday, December 1, 2026, 3:43–3:48 PM
* **Location:** Online
* **Attendees:** Aux Devarapalli
* **Remaining work after this scrum:** 6 hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Aux Devarapalli | Finished in-app reminders (T1–T7), the lint fix (T14), receipt photos (T8–T12), the screen tests (T13), the demo data (T15) and the README (T16). Lint shows 0 errors, and all 184 unit, 7 screen and 47 rule tests pass. | Review and merge the sprint branch into `main` (PR #15, T17), then build the submission ZIP. | None now. Maven Central had rate-limited downloads (HTTP 429) while Robolectric was being set up, and a local mirror worked around it. |

</div>

<div class="scrum" markdown="1">

## Daily Scrum 3

* **Date and time:** Tuesday, December 1, 2026, 11:45–11:49 PM
* **Location:** Online
* **Attendees:** Aux Devarapalli
* **Remaining work after this scrum:** 6 hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Aux Devarapalli | Merged PR #15 into `main` and built the submission ZIP. | Record the demo video (T20) on an Android emulator, running demo script rows 17–18 end to end (T19). | The only emulator available for recording has no hardware acceleration, so the app runs very slowly on it. |

</div>

<div class="scrum" markdown="1">

## Daily Scrum 4

* **Date and time:** Wednesday, December 2, 2026, 12:11–12:19 AM
* **Location:** Online
* **Attendees:** Aux Devarapalli
* **Remaining work after this scrum:** 6 hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Aux Devarapalli | Built a demo APK that uses the local Firebase emulators and the demo data, merged example scrum entries for this report (PR #16), and set up an Android 11 emulator. | Switch to a lighter Android 9 emulator and script the recording scene by scene. | Android 11 never finishes booting on the software-only emulator: its core system process keeps crashing and restarting. |

</div>

<div class="scrum" markdown="1">

## Daily Scrum 5

* **Date and time:** Wednesday, December 2, 2026, 2:38–3:00 AM
* **Location:** Online
* **Attendees:** Aux Devarapalli
* **Remaining work after this scrum:** 6 hours

| Member | Since last meeting | Today / next | Impediments |
|---|---|---|---|
| Aux Devarapalli | Got Android 9 running on the emulator, scripted the scenes, and recorded the intro and Alice's reminders inbox. | Find out why Android restarted during the recording, make the recording lighter on the emulator, and record the remaining scenes. | Android restarted in the middle of the "remind Bob" scene: the emulator was overloaded and Android's system watchdog timed out. |

</div>

## Burn-down chart

<!-- BURNDOWN -->

The work dropped from 42.5 to 6 hours in one afternoon because the features, tests and
documentation (T1–T16) were built back to back on December 1, and PR #15 (T17) was merged the
same afternoon. The line then stays flat at
6 hours through Daily Scrums 3 to 5 while the slow emulator blocked the demo video. The video
(T19, T20) was finished after Daily Scrum 5, which leaves 2.5 hours at the sprint review.

# 5. Sprint Review {: .newpage }

* **Date and time:** Wednesday, December 2, 2026, 12:18–12:32 PM
* **Location:** Online
* **Attendees:** Aux Devarapalli
* **Remaining work at the sprint review:** 2.5 hours

Between Daily Scrum 5 and the review, Android on the emulator was made stable and the remaining
scenes were recorded one at a time. The demo video was then edited and merged into `main`
(PR #17).

## 5.1 What has been done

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
* **Merged and demonstrated (T17, T19, T20):** the sprint's work is in `main` (PRs #15, #16 and
  #17). A 3:47 demo video of both features running in the app is in `docs/project-2.5/`.

**Velocity:** 30 of 30 planned story points. All seven selected stories are done.

## 5.2 What was planned but not completed, and why

* **T18, publishing the new rules to the `splitsmart-team04` Firebase project:** not done yet.
  It needs a team member with owner access to the Firebase console. Until then, reminders and
  receipts work with the local Firebase emulators, where the demo video was recorded, but the old
  rules on the live project block them. It will be done before the demo to the grader.
* **T19, the end-to-end test, was done on one emulator instead of two.** Because of that, nobody
  checked by hand that Bob's bell updates live while Alice sends a reminder. A ViewModel test
  covers that case. Zooming into a receipt, taking a photo with the camera and deleting a whole
  expense with its receipts were also not part of that run.
* **T21, the submission:** the ZIP, this report and the video are ready. Uploading them to
  Brightspace is the last step, after this review.

## 5.3 What went well during the sprint

* Both the sprint goal (in-app reminders) and the stretch goal (receipt photos) were finished, so
  all 30 planned story points were completed.
* The security rules for reminders and receipts were written together with 16 automated rule
  tests, so every rule was checked on the Firestore emulator before the app depended on it.
* The new in-memory fake repositories let us test the new screens' ViewModels without Firebase.
  The sprint added 42 unit tests and 7 screen tests, and all of them pass.
* Each feature was committed with lint and every test passing, and the sprint branch merged into
  `main` without conflicts.
* The demo data script made the demo repeatable: running it again resets the reminders and
  receipts.
* Saving an emulator snapshot before each scene meant a crash during the recording only cost one
  scene, not the whole video.

## 5.4 What could be improved going forward (process improvement actions)

* **Start earlier and spread the work out.** The whole sprint was done in two days. Next sprint,
  we will plan on the first day and hold a check-in every day. Owner: Scrum Master (Aux
  Devarapalli).
* **Share the backlog.** Every task in this sprint had the same owner. At the next sprint
  planning, every member gets at least one task and gives an update at each check-in. Owner:
  Scrum Master.
* **Record demos on a hardware-accelerated emulator.** The software-only emulator was slow and
  crashed several times, which cost hours. Next time we will record on a laptop running Android
  Studio's emulator. Owner: whoever records the demo.
* **Put deployment in the definition of done.** Publishing the rules (T18) was left to the end.
  From now on, a feature is done only when its rules are live on the Firebase project. Owner: Aux
  Devarapalli.
* **Track the sprint on a board.** Keep the tasks and remaining hours on a Trello board during the
  sprint, so the burn-down is updated as the work happens. Owner: Scrum Master.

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
| End-to-end run of demo script rows 17–18 on Android emulators | Done by Aux Devarapalli on December 2 while recording the demo video, on one Android 9 emulator with the local Firebase emulators and the demo data. Sending and receiving a reminder, read / unread, the Unread filter, Settle up, and viewing, adding and deleting a receipt all worked. Not covered: a second emulator, zoom, the camera, and deleting a whole expense. |

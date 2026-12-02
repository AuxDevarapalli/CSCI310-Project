# SplitSmart — CSCI 310 Team 04 (Project A)

SplitSmart is a native Android app (Java) for USC students and alumni to record shared
expenses, split them, see who owes whom, and record payments made outside the app. It
implements the Project 2.1 requirements (FR 1.1 – FR 5.7, NFR 1 – NFR 4) using the
Project 2.2 design: MVVM over Firebase Authentication + Cloud Firestore.

**Team 04:** Zachary Chung · Aux Devarapalli · Edward Zhao · Swayam Parekh · Brian Shi

| Document | Where |
|---|---|
| Project 2.3 implementation document | [`docs/implementation-document/Team04_Project2.3_Implementation_Document.pdf`](docs/implementation-document/Team04_Project2.3_Implementation_Document.pdf) (the PDF submitted on Brightspace; its source and build script are in the same folder) |
| Revised diagrams (PlantUML sources + images) | [`docs/implementation-document/diagrams/`](docs/implementation-document/diagrams/) |
| Firestore security rules | [`firestore.rules`](firestore.rules) |
| Project 2.5 sprint report (source and PDF) | [`docs/project-2.5/`](docs/project-2.5/) |
| Project 2.5 demo video (3:47) | [`docs/project-2.5/Team04_Project2.5_Demo.mp4`](docs/project-2.5/Team04_Project2.5_Demo.mp4) (what it shows and the script: [`demo-video-script.md`](docs/project-2.5/demo-video-script.md)) |

---

## What's new since Project 2.4 (Project 2.5 sprint)

For Project 2.5 every team adds at least one feature (Piazza @77). Our TA's reference features
for Project A (Piazza @75) were **In-App Reminders** and **Receipt Management**. We built both,
following each requirement in the post.

### 1. In-app payment reminders

| TA requirement | How SplitSmart does it |
|---|---|
| Send payment reminders to group members who owe you | **Balances** tab: a bell button appears next to every member who owes you money. It opens *"Remind Bob?"* with the amount and the group, plus an optional message (up to 200 characters). Members who owe you nothing can't be reminded. The row then shows *"Reminded 5 min. ago"*. |
| View reminders you have received | Home screen: a **bell with a live unread count** opens the new **Reminders** screen, which lists every reminder you received, newest first. It updates live while open. |
| Show the sender, amount and group | Each card shows *"Bob reminded you to pay them back"*, *Amount owed: $11.00*, *Group: Road Trip*, the message, and when it was sent. |
| Mark reminders as read or unread | **Mark as read / Mark as unread** on every card, an **Unread** filter, **Mark all as read** in the toolbar, and unread cards are bold with a dot. Opening a reminder's actions also marks it read. |
| Stored persistently | Cloud Firestore `reminders/{id}`, readable only by the sender and the recipient. |
| Extras | **Settle up** on a reminder opens the settlement form with the sender already chosen. **Delete** removes it from your inbox. Reminders still make sense after the group is renamed or deleted, because the group's name is saved with each one. |

### 2. Receipt management

| TA requirement | How SplitSmart does it |
|---|---|
| Attach receipt images when creating or editing an expense | Expense form: **Add receipt photo** → *Take a photo* (camera) or *Choose from your photos*. Up to 5 per expense. Photos are scaled to about 1600 px and compressed to at most 800 KB, so they stay readable but fit in the database. |
| View and delete uploaded receipts | **Expense details** shows the receipts as thumbnails. Tap one to view it full screen with pinch and double-tap zoom. **Delete** is in the viewer (for the person who attached it, the expense's creator and the group owner). The ✕ on the edit form removes one before saving. |
| Group members can view receipts on shared expenses | Every member of the group sees and opens every receipt. The security rules enforce this on the server too. |
| Stored persistently and linked to their expenses | Cloud Firestore `groups/{groupId}/receipts/{id}` holds the JPEG and the id of its expense. Deleting the expense or the group deletes its receipts too. |

If uploading a receipt fails (for example, the connection drops), the expense is still saved, the
form stays open and says so, and **Save** retries without creating a duplicate expense.

### 3. Quality work in this sprint

* **Lint:** `./gradlew lint` failed on `main` with an error (a raw byte-order mark in the CSV
  export). It is fixed, and lint now passes with 0 errors.
* **Tests:**
  * 42 new JUnit tests (184 in total). They include, for the first time, ViewModel tests that run
    the reminder and receipt flows against in-memory repositories.
  * 16 new security-rule tests (47 in total).
  * 7 new **screen tests** (Robolectric) that click through the real reminder and receipt screens
    on the JVM and save screenshots (section 3).
* **Demo data:** `npm run seed` now also creates two reminders for Alice (one unread) and a
  receipt on "Pizza night" in Dinner Club.

> ⚠️ **The Firestore rules changed.** Whoever owns the Firebase project must publish the new
> [`firestore.rules`](firestore.rules) (console → Firestore → Rules → paste → Publish, or
> `firebase deploy --only firestore:rules`). Until then the new features fail with "You don't
> have permission to do that." The older features are unaffected.

---

## 1. Run it (every teammate)

1. Install the latest **Android Studio**. It bundles the JDK; accept its prompts to install
   **Android SDK Platform 36** if asked.
2. Clone this repo and open the folder in Android Studio (*File → Open*). Let Gradle sync.
3. Make sure `app/google-services.json` exists (see section 2 — only one person creates it).
4. Create an emulator (*Device Manager → Create device*, e.g. Pixel 8, API 35 or 36) or plug
   in a phone, then press **Run ▶**.

Without `app/google-services.json` the project still builds and the unit tests still run,
but the app opens on a "Firebase setup needed" screen.

## 2. Firebase setup (one person, about 10 minutes)

The whole team should share **one** Firebase project so everyone sees the same data.

1. Go to <https://console.firebase.google.com> → **Create a project** (e.g. `splitsmart-team04`).
   Google Analytics is not needed.
2. On the project overview, click **Add app → Android**.
   * Package name: **`com.team04.splitsmart`** (must match exactly)
   * Nickname: SplitSmart. The SHA-1 is not needed (we only use email/password sign-in).
   * Download **`google-services.json`** and put it in the **`app/`** folder of this repo.
   * Skip the "add Firebase SDK" steps — the Gradle files already do that.
3. **Build → Authentication → Get started → Sign-in method → Email/Password → Enable → Save.**
4. **Build → Firestore Database → Create database.** Pick the *Standard* edition, any
   location (e.g. `us-west2 (Los Angeles)`), and **production mode**.
5. In **Firestore → Rules**, replace everything with the contents of
   [`firestore.rules`](firestore.rules) and click **Publish**. (Without this step every read
   fails with *"You don't have permission to do that."*)
6. Commit `app/google-services.json` so teammates get it with `git pull`.
   ⚠️ Keep this GitHub repository **private** — other teams build the same app, and the file
   identifies our Firebase project.
7. Optional: *Project settings → Users and permissions* → add teammates so they can browse
   the data in the console.

No composite indexes are needed: every query is either a single document read or a
single-field filter, and sorting happens in the app.

## 3. Tests

```bash
./gradlew test
```

Runs the 184 JUnit tests. They cover:
* the business logic: money parsing and formatting, every split method and the FR 3.5 rounding
  rule, pairwise balances, validation, history filtering and case-sensitive search, monthly
  summaries, and the member-management helpers;
* the Project 2.4 white-box tests;
* the Project 2.5 reminder and receipt logic and ViewModels, with in-memory repositories.

They need no Firebase.

### Project 2.5 screen tests (optional)

```bash
./gradlew testDebugUnitTest -Psplitsmart.screenTests
```

Runs 7 extra Robolectric tests with in-memory data, no emulator needed. They open the real
balance page, home screen, reminders inbox, expense details, receipt viewer and expense form.
They click through each flow, check the results, and save screenshots to
`app/build/outputs/screens/`. The first run downloads an Android runtime (about 150 MB), which is
why they are opt-in.

### Project 2.4 testing

The team's testing document lists every test with its location, inputs, rationale, result,
and any bug it found. Each member wrote at least five Espresso black-box tests (in
`app/src/androidTest/.../ui/`) and five JUnit white-box tests (in `app/src/test/.../logic/`):

| Member | Black-box tests | White-box tests |
|---|---|---|
| Zachary Chung | `ZacharyHistorySummaryBlackBoxTest` (ZC-B01 to ZC-B05) | `ZacharyHistorySummaryTest` (ZC-W01 to ZC-W05) |
| Aux Devarapalli | `AuxExpenseFormBlackBoxTest` (AD-B01 to AD-B05) | `AuxExpenseSplitTest` (AD-W01 to AD-W05) |
| Edward Zhao | `EdwardRegistrationBlackBoxTest` (EZ-B01 to EZ-B10) | `EdwardExpenseValidationTest` (EZ-W01 to EZ-W10) |
| Swayam Parekh | `SwayamGroupFormBlackBoxTest` (SW-B01 to SW-B05) | `SwayamCalculationEdgeTest` (SW-W01 to SW-W05) |
| Brian Shi | `BrianBalanceBlackBoxTest` (BR-B01 to BR-B05) | `BrianBalancePresentationTest` (BR-W01 to BR-W05) |

Run all local tests and generate JaCoCo coverage:

```bash
./gradlew jacocoDebugUnitTestReport
```

The HTML report is `app/build/reports/jacoco/jacocoDebugUnitTestReport/html/index.html`.
Coverage measures business logic and models, excluding Android UI and Firebase code. With
all 142 unit tests it is 737/784 lines (94.0%), 450/552 branches (81.5%), and 3,639/3,998
instructions (91.0%).

Most black-box tests sign in as the demo users, so start the local Firebase emulators and
seed them first, then run the Android suite with an Android emulator running:

```bash
cd firestore-tests && npm install && npm run emulators          # terminal 1, leave running
cd firestore-tests && npm run seed:emulator                      # terminal 2
./gradlew connectedDebugAndroidTest -Psplitsmart.emulatorHost=10.0.2.2
```

To run one class, add
`-Pandroid.testInstrumentationRunnerArguments.class=com.team04.splitsmart.ui.<ClassName>`.
The build flag keeps the tests off the shared Firebase backend, and they fail early without
it. Edward's registration and login tests stop at input validation, so they need no
Firebase emulators. The four Android panel tests (`CategoryBreakdownPanelTest`,
`SpendingInsightsPanelTest`) are component tests and are not counted among the 30
black-box tests. `docs/testing-document/` holds the generator and captured evidence from
Edward's earlier standalone report.

Security-rule tests (optional, needs Node.js 20+ and Java 21; starts the Firestore emulator):

```bash
cd firestore-tests && npm install && npm test
```

47 tests check NFR 4 on the server side: members-only access, owner-only group changes,
creator-only edits, locked USC email/ID, unique USC IDs, valid document contents, settlements
recorded by either the payer or the receiver (but never by a third member), and the
leave / remove member / transfer ownership rules. They also cover the Project 2.5 additions:
* **Reminders:** only between members of the same group; amount, message and group name checked;
  visible only to the two people involved; only the recipient flips read/unread.
* **Receipts:** every member can view them; only the expense's creator attaches them; size and
  fields are checked; the uploader, the expense's creator or the owner can delete them, including
  when the expense or group is deleted.

### Running the whole app against local Firebase emulators (optional)

Useful for testing without creating accounts in the shared Firebase project:

```bash
cd firestore-tests && npm run emulators                     # terminal 1 (after npm install)
cd firestore-tests && npm run seed:emulator                 # terminal 2: optional demo data
./gradlew installDebug -Psplitsmart.emulatorHost=10.0.2.2   # Android emulator running
```

`10.0.2.2` is how the Android emulator reaches your computer. Builds without the flag always use
the real Firebase project.

## 4. Demo (what the TA checks)

The TA's *Project 2.3 Demo Checklist* asks for four test accounts, at least two groups with
different owners, a group to delete, and records in more than one month. The app always stamps
today's date, so past-month records have to be prepared in the database. One command does all
of it:

```bash
cd firestore-tests && npm install && npm run seed   # real splitsmart-team04 project
```

Use `npm run seed:emulator` instead to fill the local emulators (section 3). The script signs in
as each demo user and writes through the normal security rules. Running it again first deletes
every group the demo accounts own, so the demo always starts from the state below. It never
touches anyone else's groups.

**Demo accounts** (password for all four: `splitsmart-demo`):
`alice.demo@usc.edu`, `bob.demo@usc.edu`, `carol.demo@usc.edu`, `david.demo@usc.edu`.
Switch users with *Profile → Log out*, or run two emulators.

| Group (owner) | What it shows | Expected numbers |
|---|---|---|
| **Apartment 4B** (Alice) | Separate totals (Feature 4) | Groceries $20.00 (Alice paid; Alice, Bob), Cleaning supplies $10.00 (Alice paid; Alice, Carol), Gas for the car $8.00 (David paid; David, Alice). Alice: **$15.00 to receive, $4.00 to pay**. |
| **Road Trip** (Bob) | Debts add up and offset | Gas $20.00 + Snacks $10.00 (Bob paid; Bob, Alice), Parking $8.00 (Alice paid; Alice, Bob). Alice owes Bob **$11.00**; a $5.00 settlement leaves **$6.00**. Carol is settled up. |
| **Study Group** (Carol) | No simplifying across pairs; recording an expense you're not part of | Textbook $20.00 (Bob paid; Bob, Alice), Printing $20.00 (Carol paid; Carol, Bob, *recorded by Alice*). Alice owes Bob $10.00, Bob owes Carol $10.00, **no** Alice–Carol balance. |
| **Dinner Club** (David) | Splits, history, search, settlements from both sides, two months of summaries | This month: Pizza night $30.00 Food (Alice paid, equal $10.00 each for Alice, Bob, Carol), Uber to the concert $20.00 Transportation (Bob paid; Bob, Carol), Carol → Alice $5.00 "Venmo for pizza" (recorded by Carol, who paid), Carol → Bob $4.00 "Cash" (recorded by Bob, who was paid). Last month: Concert tickets $30.00 Entertainment (percentage: David 50% $15.00, Bob 30% $9.00, Alice 20% $6.00, Carol 0%), Farmers market $30.00 Food (exact: David $15.00, Bob $10.00, Alice $5.00, Carol $0.00). Summary: this month **2 expenses, $50.00** (Food $30.00 + Transportation $20.00, settlements excluded); last month **2 expenses, $60.00**. Alice: receive $15.00, pay $11.00. |
| **Delete Me** (Alice) | Deleting a group removes its expenses and settlements | Test expense $12.00 and Bob's $6.00 settlement. |

**Settled-expense policy** (the checklist asks you to explain it): SplitSmart uses the accepted
*"allow changes"* policy. Expenses stay editable by their creator even after a settlement, because
balances are always recalculated from every expense and settlement. If an edit makes a settlement
larger than the new debt, the balance flips: for example, Bob settles his $10.00 with Alice, Alice
then edits the expense so Bob's share is $6.00, and Alice now owes Bob $4.00. Nothing is locked, so
deleting a settlement simply restores the debt it paid off. New settlements are still limited to
what is currently owed.

Demo script. You can combine rows, and doing the required features before the extras is safest:

| # | Requirement | What to show |
|---|---|---|
| 1 | FR 1.1–1.2 | Register Alice. Show errors for a non-`@usc.edu` email, a 9-digit USC ID, and re-using an email / USC ID that is already registered. |
| 2 | FR 1.3 | Log out, log back in (and a wrong password error). Profile: change the name; USC email and USC ID are read-only. |
| 3 | FR 1.4–1.6 | Create "Roommates" (description optional). Members tab: add Bob and Carol by USC email; show the errors for an unregistered email and an existing member. Show Bob sees the group after refresh. |
| 4 | FR 1.7 | As Bob, the Edit/Delete group menu items are missing. As Alice, edit the name. (Delete the group at the end of the demo.) |
| 5 | FR 2.1–2.6, 3.1–3.2, 3.6 | Add "Groceries" $10.00, payer Alice, equal split with Bob and Carol → preview shows $3.34 / $3.33 / $3.33. Show the date is automatic, Other is the default category, the payer can't be unchecked, and saving needs at least one other participant. |
| 6 | FR 2.3, 3.3 | Exact split: amounts that don't add up show "Amounts add up to $28.00, not $30.00" and Save is refused; "Fill evenly" helps. Show an amount with 3 decimals is rejected. |
| 7 | FR 3.4–3.5 | Percentage split $10.01 at 50/50 → $5.01 and $5.00. Percentages that don't total 100% are refused. |
| 8 | FR 4.1–4.4 | Balances tab: total to pay and total to receive shown separately, one line per member ("Bob owes you …", "You owe …", "settled up"). Show a chain (Alice→Bob→Carol) is **not** simplified. |
| 9 | FR 5.1–5.2 | Settlements from **either side**. As Alice in Road Trip: *Settle up → I paid → Bob*; $0 and more than $11.00 are refused; $5.00 leaves $6.00. As Alice in Dinner Club: Balances → *Record payment* next to Carol (*I was paid*). The details screen shows who recorded each settlement. |
| 10 | FR 5.4–5.6 | History: newest first, settlements labeled "Settlement"; keyword search on titles and notes ("cheese" finds an expense note, "cash" a settlement note); turn on **Match case**: "Pizza" finds only Pizza night, "pizza" only the "Venmo for pizza" settlement; filter by type, category, member; flip the sort order; open a transaction for full details. |
| 11 | FR 2.7–2.9, 5.3 | Edit an expense (balances/history/summary update) and delete one with the confirmation dialog. As another member, Edit/Delete are hidden. Same for a settlement. |
| 12 | FR 5.7 | Summary tab: pick a month; number of expenses, total, and per-category totals that add up; settlements excluded. |
| 13 | NFR 1, 3 | Close and reopen the app: data is still there. Changes made on device A appear on device B after pull-to-refresh. |
| 14 | Live updates | With both devices on the same group, add an expense on device A: device B's History and Balances update **without** refreshing. Add someone to a group: it appears on their home screen immediately. |
| 15 | Member management | As the owner, Members tab → ⋮ next to Carol → *Remove from group* while she still owes money → refused with the amount. As Bob (settled up), menu → *Leave group*. As the owner, ⋮ → *Make owner* on another member, then show the old owner now sees *Leave group* instead of Edit/Delete. Bob's old expenses still show his name. |
| 16 | Extras | Home screen totals per group, "you lent / you borrowed" in history, Settle-up and Record-payment shortcuts on balances, Match case search, Share balances, month picker, dark mode. |
| 17 | **2.5: Reminders** | As Alice: the home-screen bell shows **1**. Open it: Bob's unread reminder (Road Trip, $11.00, with a message) and David's read one. Mark as read / unread, try the Unread filter, then *Settle up* from Bob's reminder. Go to Dinner Club → Balances → the bell next to Bob ($10.00) → add a message → *Send reminder*. As Bob (second emulator): the bell shows **1** without refreshing, and the reminder shows Alice, $10.00 and Dinner Club. Carol, who owes Alice nothing in Road Trip, has no bell. |
| 18 | **2.5: Receipts** | As Bob, open *Pizza night* in Dinner Club: the receipt is under **Receipts (1)**. Tap it, zoom in, and note that Bob has no delete button. As Alice: Edit → *Add receipt photo* → *Take a photo* (the emulator's camera works) → Save. The details now show 2 receipts. Open one → Delete. Deleting an expense removes its receipts too. |

History also supports month filtering and CSV export. Summary includes an interactive six-month chart. Group owners can change the shared photo from **Edit group**.

## 5. How the code is organized

`app/src/main/java/com/team04/splitsmart/` follows the 2.2 design's six components:

| Component | Package | Main classes |
|---|---|---|
| C1 UI Views | `ui` | `LoginActivity`, `RegisterActivity`, `GroupListActivity`, `ProfileActivity`, `GroupFormActivity`, `GroupDetailActivity` (+ `HistoryFragment`, `BalanceFragment`, `SummaryFragment`, `MembersFragment`), `ExpenseFormActivity`, `SettlementFormActivity`, `TransactionDetailActivity`, `ConfirmDialog`, adapters and helpers |
| C2 ViewModels | `viewmodel` | `BaseViewModel` and one ViewModel per screen, `ViewModelFactory`, `AppContainer` |
| C3 Business logic & model | `logic.validation`, `logic.split`, `logic.balance`, `logic.history`, `model` | `Money`, `InputValidator`, `DateProvider`, `SplitCalculator`, `BalanceCalculator`, `HistoryFilter`, `SummaryCalculator`; `User`, `Group`, `Expense`, `Settlement`, `Share`, enums |
| C4 Repositories | `data` | `AuthRepository`, `UserRepository`, `GroupRepository`, `TransactionRepository`, `DataCallback`, `FirestoreMapper` |
| C5 / C6 | Firebase SDK | Firebase Authentication, Cloud Firestore (+ `firestore.rules`) |

Rules of thumb that keep the design intact:

* **Views only talk to ViewModels**; ViewModels call the engines (C3) and repositories (C4);
  **only `data/` touches Firebase.**
* **Money is always `long` cents** (`Money.parseDollars` / `Money.format`); never `double`.
* **Balances are computed on demand** from the transactions (`BalanceCalculator`), never stored.
* Every write is checked three times: the UI hides the action, the ViewModel re-checks the
  owner/creator, and `firestore.rules` enforces it on the server.

Firestore layout (see `FirestoreMapper`):

```
users/{uid}                         name, uscEmail, uscId, createdAt
uscIds/{uscId}                      uid                       (reserves the USC ID, FR 1.2)
groups/{groupId}                    name, description, ownerId, memberIds[], createdAt, photo?
groups/{groupId}/transactions/{id}  type, creatorId, date (YYYY-MM-DD), createdAt, updatedAt, note
    EXPENSE:    title, totalCents, category, payerId, splitMethod, shares[], participantIds[]
    SETTLEMENT: payerId, receiverId, amountCents
groups/{groupId}/receipts/{id}      transactionId, uploaderId, createdAt, width, height, image (JPEG)   (2.5)
reminders/{id}                      groupId, groupName, senderId, recipientId, amountCents,
                                    message, createdAt, read                                        (2.5)
```

## 6. Ideas for improving it further

* Push notifications (Firebase Cloud Messaging) for reminders and new expenses, so they arrive
  while the app is closed. In-app reminders (Project 2.5) are the first step. Push needs a
  Cloud Function, and therefore the paid Blaze plan.
* Reading the total off a receipt photo (on-device text recognition) to fill in the amount.
* Broader Espresso system tests for groups, expenses, and settlements, and ViewModel tests with fake repositories.
* A charts library for the monthly summary (charts are optional and not graded).

## 7. Troubleshooting

* **"Firebase setup needed" screen** — `app/google-services.json` is missing; see section 2.
* **"You don't have permission to do that."** — the rules in `firestore.rules` were not
  published, or the Firestore database was not created.
* **Gradle JDK errors** — *Settings → Build Tools → Gradle → Gradle JDK*: choose the bundled
  JetBrains Runtime (JDK 17 or 21).
* **SDK 36 not found** — *Tools → SDK Manager* → install Android 16 (API 36).

## 8. How this was verified

### Project 2.5 additions

* A full Gradle build, `./gradlew lint` (0 errors) and all 184 JUnit tests pass on Linux with the
  real Android SDK 36 and libraries.
* The 7 screen tests in section 3 click through the reminder and receipt screens and check their
  text, buttons and saved data. They saved the screenshots in `docs/project-2.5/screens/`.
* All 47 security-rule tests pass on the Firestore emulator.
* `npm run seed:emulator` was run twice against the Auth and Firestore emulators with the new
  rules. The second run also checks that old reminders and receipts are cleaned up.
* **Still to do on a real device:** an end-to-end run of rows 17–18 of the demo script on an
  Android emulator or phone, against the published rules. Two parts can't be checked on the JVM:
  the camera app and live updates between two devices.

### Project 2.3 and 2.4

The app follows our 2.1 requirements and 2.2 design. It has been verified as follows:

* full Gradle build (`./gradlew assembleDebug`) with the real libraries;
* 74 JUnit tests for the business logic, all passing;
* `firestore.rules` tested against the real Firestore emulator (29 tests, all passing);
* an end-to-end run on an Android 15 emulator against the local Firebase emulators:
  registration and login (with error cases), profile, groups and members, equal and percentage
  splits, balances, settlements and their limits, history search, the monthly summary, group
  deletion, live updates and member management;
* a full pass through the TA's *Project 2.3 Demo Checklist* on an Android 15 emulator with the
  demo data from section 4, item by item:
  * **Feature 1:** each registration rejection (non-USC email, 9-digit ID, 10 characters with
    a letter, taken email, taken USC ID); rename, logout and a wrong password; a blank group
    name; adding members, including both error messages; a non-owner seeing members but no
    add/edit/delete; renaming; and deleting a group, after which its expense and settlement
    were gone from the database.
  * **Feature 2:** $0, negative and 3-decimal amounts refused; an expense recorded for others
    by a non-participant; editing payer, participants and amount; Cancel and Delete on the
    confirmation.
  * **Features 3 and 4:** every split example and rejection, including $0.00 and 0% shares;
    every balance example in section 4; balances updating after creating, editing and deleting
    expenses and settlements.
  * **Feature 5:** settlements from both sides; type, category and member filters; both sort
    orders; Match case; a non-participant viewing an expense; editing last month's expense,
    which kept its date and moved only that month's total; an empty month showing
    0 expenses and $0.00.
  * **Extras:** Share balances and dark mode.
  * No SplitSmart crash was logged.

**Whenever a pull request changes `firestore.rules`, whoever owns the Firebase project must
re-publish it** (console → Firestore → Rules, or `firebase deploy --only firestore:rules`).
Otherwise the new behavior fails with "You don't have permission to do that." For example,
recording a payment you received needs the current rules.

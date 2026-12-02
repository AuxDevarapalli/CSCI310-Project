# Project 2.5 demo video script (about 3 minutes)

Piazza @77: *"Your Project 2.5 submission must include a demo video that briefly introduces your
new feature and demonstrates how it works."* This script covers both features. If you want a
shorter video, record only Part A (reminders), our main sprint goal.

## The recorded video

[`Team04_Project2.5_Demo.mp4`](Team04_Project2.5_Demo.mp4) (3:47) is the demo video to submit.
It was recorded in the real app on an Android emulator, using the demo accounts and the data from
`npm run seed`. It follows this script, with three differences:

* Alice and Bob take turns on one emulator (Alice logs out, Bob logs in), so the live update of
  Bob's bell is not shown.
* The receipt is not zoomed in.
* The new receipt comes from **Choose from your photos**, not the camera.

The emulator was slow, so the waiting time after each tap was cut out. Captions on the right
explain each step. There is no voice-over; to add one, record yourselves reading the captions and
put the audio under the video (iMovie or QuickTime works). The rest of this file is the script, in
case you want to record it again.

## Before recording (10 minutes)

1. Publish the new [`firestore.rules`](../../firestore.rules): Firebase console → Firestore →
   Rules → paste → **Publish**. Or, from the repository root, run
   `firebase deploy --only firestore:rules`.
2. Load the demo data: `cd firestore-tests && npm install && npm run seed`. This creates
   Alice's two reminders and the receipt on *Pizza night*.
3. Start **two** Android emulators, e.g. Pixel 8 API 35, both running the app.
   * Emulator 1: log in as `alice.demo@usc.edu`.
   * Emulator 2: log in as `bob.demo@usc.edu`.
   * The password for both is in README section 4.
4. Screen-record both emulators side by side. On a Mac, QuickTime → New Screen Recording works.

## Part A: in-app payment reminders (about 1:45)

| Time | Show | Say (roughly) |
|---|---|---|
| 0:00 | Alice's home screen | "For Project 2.5 we added the two features our TA suggested. First, in-app payment reminders." |
| 0:10 | Point at the bell with **1** | "The bell shows how many unread payment reminders Alice has." |
| 0:15 | Tap the bell | "This is her inbox. Each reminder shows who sent it, how much she owes, which group it's for, and the sender's message. Unread ones are bold, with a dot." |
| 0:30 | *Mark as read*, then *Mark as unread*; tap the **Unread** filter, then **All** | "She can mark reminders read or unread, and filter to just the unread ones." |
| 0:45 | Back to home → **Dinner Club** → **Balances** | "Now Alice sends one. Bob owes her ten dollars for pizza, so there's a bell next to Bob. Members who don't owe her anything don't get one." |
| 1:00 | Tap the bell next to Bob, type "Pizza money from Friday 🍕", **Send reminder** | "The dialog shows the amount and the group, and she can add a message." |
| 1:10 | Point at "Reminded just now" | "The balance row now shows when she last reminded Bob." |
| 1:15 | Switch to **Bob's** emulator (don't touch it first) | "On Bob's phone the bell updated live. It now shows 1, with no refresh." |
| 1:25 | Bob opens the reminder | "It shows Alice, $10.00 and Dinner Club, with her message. Reminders are stored in Firestore, so they're still here after restarting the app." |
| 1:35 | Bob taps **Settle up** | "Settle up opens the payment form with Alice already chosen, so Bob can record that he paid." |

## Part B: receipt management (about 1:15)

| Time | Show | Say (roughly) |
|---|---|---|
| 1:45 | Bob: Dinner Club → History → **Pizza night** | "Second feature: receipts. Every group member can see the receipts attached to an expense." |
| 1:55 | Tap the receipt, pinch to zoom, double-tap | "Tap one to see it full screen and zoom in to read it. Bob didn't attach it, so he has no delete button." |
| 2:10 | Switch to Alice: Pizza night → **Edit** → **Add receipt photo** → **Take a photo** → shutter → **Save changes** | "Receipts are attached when you create or edit an expense, from the camera or from your photos. The app shrinks the photo so it's stored with the expense in the database." |
| 2:30 | Pizza night details now say **Receipts (2)** | "Now there are two." |
| 2:35 | Open the new one → **Delete** → confirm | "The person who attached it, the expense's creator or the group owner can delete a receipt." |
| 2:45 | (Optional) Delete the whole expense | "Deleting an expense also deletes its receipts." |
| 2:55 | End on the home screen | "Both features are protected by our Firestore security rules, which we also test automatically. Thanks!" |

## Tips

* If the bell or the Remind button says "You don't have permission to do that.", the new rules
  haven't been published yet (step 1).
* The emulator's camera shows a test scene, which is fine for the video. You can also drag an image
  file onto the emulator window and use **Choose from your photos**.
* Re-running `npm run seed` resets the demo data, so you can record again.

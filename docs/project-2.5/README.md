# Project 2.5 sprint (Team 04)

| File | What it is |
|---|---|
| `sprint-report.md` | The sprint report text. **Edit this.** |
| `Team04_Project2.5_Sprint_Report.pdf` | The PDF built from it. Every page says **DRAFT** until no `{{TODO}}` is left. |
| `build.py` | Rebuilds the PDF: `python3 build.py`. Needs `pip3 install markdown` and Google Chrome. |
| `Team04_Project2.5_Demo.mp4` | **The demo video (3:47).** Both new features in the real app, with captions. Submit this. |
| `demo-video-script.md` | What the demo video shows, and the script if you want to record it again. |
| `scrum-and-review-examples.md` | What each daily scrum and the sprint review must contain, with one filled-in **example** of each (made-up values, format only). |
| `screens/` | Screenshots of the new screens, made by the screen tests (`./gradlew testDebugUnitTest -Psplitsmart.screenTests`). |

## What the team still has to do

The rubric gives 30 points for at least **five daily scrums** and 10 for the **sprint review**.
These have to be real meetings. A 10–15 minute call is enough. For each one:

1. Fill in the date, start and end time, location (e.g. "Discord voice" or "Leavey Library"),
   and who attended.
2. Fill in one short sentence per person for each question: done since the last meeting, doing
   next, impediments.
3. Fill in **remaining work** in hours: the estimates of the sprint backlog tasks (section 3.2)
   that are not finished yet. The burn-down chart is drawn from these numbers.

You can paste this into the group chat before each stand-up and send the answers back:

```
Scrum #__  date __  start __  end __  where __  attendees __
<name>: did: ___ / next: ___ / blockers: ___
Remaining work after this scrum: __ hours
```

For the **sprint review** at the end, fill in:
* the time, place and attendees;
* section 5.1: confirm what is listed and delete anything not done;
* section 5.2: what was planned but not done, and why;
* sections 5.3 and 5.4: the team's own points;
* the velocity (story points completed out of 30).

Also give the open tasks T17–T21 in section 3.2 an owner. Then run `python3 build.py`. When no
TODO is left, the DRAFT marks disappear.

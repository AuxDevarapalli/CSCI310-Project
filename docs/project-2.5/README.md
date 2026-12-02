# Project 2.5 sprint (Team 04)

| File | What it is |
|---|---|
| `sprint-report.md` | The sprint report text. |
| `Team04_Project2.5_Sprint_Report.pdf` | **The sprint report to submit**, built from `sprint-report.md`. (A report that still has a `{{TODO}}` builds with **DRAFT** on every page.) |
| `Team04_Project2.5_Sprint_Report.docx` | The same report as a Word file, to open and edit in Google Docs (File → Open → Upload). Built with `python3 build_docx.py`. |
| `build_docx.py`, `build_docx.js` | Build the .docx from `sprint-report.md` (needs Node.js with `npm install docx`, and Chrome for the chart). |
| `build.py` | Rebuilds the PDF: `python3 build.py`. Needs `pip3 install markdown` and Google Chrome. |
| `Team04_Project2.5_Demo.mp4` | **The demo video (3:47).** Both new features in the real app, with captions. Submit this. |
| `demo-video-script.md` | What the demo video shows, and the script if you want to record it again. |
| `scrum-and-review-examples.md` | What each daily scrum and the sprint review must contain, with one filled-in **example** of each (made-up values, format only). |
| `screens/` | Screenshots of the new screens, made by the screen tests (`./gradlew testDebugUnitTest -Psplitsmart.screenTests`). |

## What is left

The report is complete: the plan, five daily scrums, the burn-down chart and the sprint review.
They are written from the check-ins held during the sprint (December 1 to 2) and the work in the
repository. Still to do:

1. **T18:** publish `firestore.rules` to the `splitsmart-team04` Firebase project (Firebase
   console → Firestore → Rules → paste → **Publish**), before the demo to the grader.
2. **T21:** submit the ZIP, `Team04_Project2.5_Sprint_Report.pdf` and
   `Team04_Project2.5_Demo.mp4` on Brightspace.

To change the report, either edit the .docx in Google Docs and download it as a PDF, or edit
`sprint-report.md` and run `python3 build.py` (PDF) and `python3 build_docx.py` (.docx).

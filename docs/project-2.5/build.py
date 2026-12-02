#!/usr/bin/env python3
"""Builds Team04_Project2.5_Sprint_Report.pdf from sprint-report.md.

    python3 build.py              # writes the PDF next to this script
    python3 build.py out.pdf      # or somewhere else

Needs Python 3 with the "markdown" package (pip3 install markdown) and Google Chrome or
Chromium (found automatically; set CHROME=/path/to/chrome to choose one).

While the report still contains {{TODO: ...}} placeholders, they are highlighted and every
page says DRAFT, so an unfinished report is never mistaken for the final one. The burn-down
chart is drawn from the "Remaining work after this scrum: N hours" line of each daily scrum,
plus the "Remaining work at the sprint review: N hours" line, if there is one.
"""
import html
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

try:
    import markdown
except ImportError:
    sys.exit("The 'markdown' package is missing. Install it with:  pip3 install markdown")

HERE = Path(__file__).resolve().parent
SOURCE = HERE / "sprint-report.md"
HTML_OUT = HERE / "sprint-report.html"
PDF_OUT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else HERE / "Team04_Project2.5_Sprint_Report.pdf"
TODO = re.compile(r"\{\{\s*TODO\s*:?\s*(.*?)\}\}", re.S)
PLANNED_HOURS_ROW = re.compile(r"\|\s*\*\*Total\*\*\s*\|\s*\*\*([\d.]+)\*\*")
REMAINING = re.compile(r"\*\*Remaining work after this scrum:\*\*\s*([^\n]*)")
REVIEW_REMAINING = re.compile(r"\*\*Remaining work at the sprint review:\*\*\s*([^\n]*)")

CSS = """
@page {
  size: letter;
  margin: 0.9in 0.9in 0.8in 0.9in;
  @bottom-left { content: "Team 04, SplitSmart Sprint Report (Project 2.5)%(draft)s";
                 font: 7.5pt "Liberation Serif", "Times New Roman", Times, serif; color: #222; }
  @bottom-right { content: counter(page) " / " counter(pages);
                  font: 7.5pt "Liberation Serif", "Times New Roman", Times, serif; color: #222; }
}
@page wide { size: letter landscape; margin: 0.6in 0.6in 0.7in 0.6in; }
html { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
body { font-family: "Liberation Serif", "Times New Roman", Times, serif; font-size: 11.5pt;
       line-height: 1.36; color: #000; margin: 0; }
h1 { font-size: 16pt; margin: 22pt 0 8pt; break-after: avoid; }
h1.newpage { break-before: page; }
h2.newpage { break-before: page; }
h2 { font-size: 13pt; margin: 16pt 0 6pt; break-after: avoid; }
p, li { orphans: 3; widows: 3; }
p { margin: 0 0 8pt; }
ul { margin: 0 0 8pt; padding-left: 18pt; }
code { font-family: "Liberation Mono", Menlo, Consolas, monospace; font-size: 0.86em; }
table { border-collapse: collapse; width: 100%%; margin: 6pt 0 12pt; font-size: 10pt; line-height: 1.28; }
th, td { border: 0.75pt solid #888; padding: 3.5pt 5pt; vertical-align: top; text-align: left; }
th { background: #EEEEEE; }
tr { break-inside: avoid; }
.todo { background: #FFF2A8; color: #7A4B00; font-family: "Liberation Sans", Arial, sans-serif;
        font-size: 0.85em; padding: 0 3pt; border-radius: 2pt; }
.draft-banner { border: 1.5pt solid #B26A00; background: #FFF6D6; color: #6B4200;
                font-family: "Liberation Sans", Arial, sans-serif; font-size: 10pt;
                padding: 6pt 9pt; margin: 0 0 14pt; }
.title-page { text-align: center; padding-top: 2in; break-after: page; }
.title-page .course { font-size: 13pt; margin-bottom: 40pt; }
.title-page .name { font-size: 30pt; font-weight: bold; margin-bottom: 6pt; }
.title-page .doc { font-size: 15pt; margin-bottom: 52pt; }
.title-page .team { font-size: 14pt; font-weight: bold; margin-bottom: 14pt; }
.title-page .authors { font-size: 12pt; line-height: 1.6; margin: 0 0.3in 40pt; }
.title-page .meta { font-size: 12pt; line-height: 1.5; }
.burndown { width: 100%%; max-width: 6.3in; display: block; margin: 4pt auto 10pt; }
.shots { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10pt; }
.shots figure { margin: 0; break-inside: avoid; text-align: center; }
.scrum { break-inside: avoid; }
.shots img { width: 100%%; border: 0.75pt solid #999; border-radius: 4pt; }
.shots figcaption { font-size: 8.5pt; line-height: 1.25; margin-top: 3pt; }
"""


def find_chrome():
    candidates = [
        os.environ.get("CHROME"),
        "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
        "/Applications/Chromium.app/Contents/MacOS/Chromium",
        shutil.which("google-chrome"),
        shutil.which("google-chrome-stable"),
        shutil.which("chromium"),
        shutil.which("chromium-browser"),
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    ]
    for candidate in candidates:
        if candidate and Path(candidate).exists():
            return candidate
    sys.exit("Google Chrome or Chromium was not found. Set CHROME=/path/to/chrome and run again.")


def hours(text):
    match = re.match(r"\s*([\d.]+)", text)
    return float(match.group(1)) if match and not TODO.search(text) else None


def burndown_svg(planned, remaining, labels=None):
    """An SVG line chart: ideal burn-down (dashed) and the remaining work after each scrum."""
    if planned is None or not remaining or all(r is None for r in remaining):
        return ('<p><span class="todo">TODO: the chart appears once each daily scrum has its '
                '"Remaining work" number.</span></p>')
    width, height, left, right, top, bottom = 620, 300, 66, 34, 22, 46
    points = [planned] + remaining
    count = len(points) - 1
    highest = max(planned, max(r for r in remaining if r is not None))
    step = 5 if highest <= 25 else 10 if highest <= 60 else 20
    top_value = max(step, step * -(-highest // step))

    def x(i):
        return left + (width - left - right) * i / max(count, 1)

    def y(value):
        return top + (height - top - bottom) * (1 - value / top_value)

    parts = [f'<svg class="burndown" viewBox="0 0 {width} {height}" xmlns="http://www.w3.org/2000/svg" '
             'font-family="Liberation Sans, Arial, sans-serif" font-size="11">']
    for tick in range(int(top_value // step) + 1):
        value = tick * step
        parts.append(f'<line x1="{left}" x2="{width - right}" y1="{y(value):.1f}" y2="{y(value):.1f}" '
                     'stroke="#DDD" stroke-width="1"/>')
        parts.append(f'<text x="{left - 6}" y="{y(value) + 4:.1f}" text-anchor="end" fill="#444">'
                     f'{value:g}</text>')
    for i in range(count + 1):
        label = "Plan" if i == 0 else (labels[i - 1] if labels else f"Scrum {i}")
        parts.append(f'<text x="{x(i):.1f}" y="{height - bottom + 18}" text-anchor="middle" '
                     f'fill="#444">{label}</text>')
    parts.append(f'<text x="16" y="{(top + height - bottom) / 2:.0f}" fill="#444" '
                 f'transform="rotate(-90 16 {(top + height - bottom) / 2:.0f})" text-anchor="middle">'
                 'Remaining work (hours)</text>')
    parts.append(f'<line x1="{x(0):.1f}" y1="{y(planned):.1f}" x2="{x(count):.1f}" y2="{y(0):.1f}" '
                 'stroke="#888" stroke-width="2" stroke-dasharray="6 5"/>')
    actual = [(x(i), y(v)) for i, v in enumerate(points) if v is not None]
    path = " ".join(f"{px:.1f},{py:.1f}" for px, py in actual)
    parts.append(f'<polyline points="{path}" fill="none" stroke="#990000" stroke-width="2.5"/>')
    for (px, py), value in zip(actual, [v for v in points if v is not None]):
        parts.append(f'<circle cx="{px:.1f}" cy="{py:.1f}" r="4" fill="#990000"/>')
        parts.append(f'<text x="{px:.1f}" y="{py - 8:.1f}" text-anchor="middle" fill="#990000">{value:g}</text>')
    legend_y = height - 10
    parts.append(f'<line x1="{left}" x2="{left + 26}" y1="{legend_y - 4}" y2="{legend_y - 4}" stroke="#888" '
                 'stroke-width="2" stroke-dasharray="6 5"/>'
                 f'<text x="{left + 32}" y="{legend_y}" fill="#444">Ideal</text>'
                 f'<line x1="{left + 90}" x2="{left + 116}" y1="{legend_y - 4}" y2="{legend_y - 4}" '
                 'stroke="#990000" stroke-width="2.5"/>'
                 f'<text x="{left + 122}" y="{legend_y}" fill="#444">Actual remaining work</text>')
    parts.append("</svg>")
    return "".join(parts)


def main():
    text = SOURCE.read_text(encoding="utf-8")
    text = re.sub(r"<!--.*?-->", lambda m: m.group(0) if "BURNDOWN" in m.group(0) else "", text,
                  flags=re.S)
    planned_match = PLANNED_HOURS_ROW.search(text)
    planned = float(planned_match.group(1)) if planned_match else None
    remaining = [hours(value) for value in REMAINING.findall(text)]
    labels = [f"Scrum {i + 1}" for i in range(len(remaining))]
    review = REVIEW_REMAINING.search(text)
    if review and hours(review.group(1)) is not None:
        remaining.append(hours(review.group(1)))
        labels.append("Review")

    todos = []

    def mark(match):
        todos.append(match.group(1).strip())
        label = match.group(1).strip()
        return '<span class="todo">TODO' + (": " + html.escape(label) if label else "") + "</span>"

    text = TODO.sub(mark, text)
    body = markdown.markdown(text, extensions=["tables", "md_in_html", "attr_list", "sane_lists"],
                             output_format="html5")
    body = body.replace("<!-- BURNDOWN -->", burndown_svg(planned, remaining, labels))
    draft = bool(todos)
    banner = ""
    if draft:
        banner = (f'<div class="draft-banner"><b>DRAFT.</b> {len(todos)} item(s) are still marked '
                  "TODO (highlighted). Fill them in with what really happened, then rebuild.</div>")
        body = body.replace("<h1>1. Project Title and Authors</h1>",
                            banner + "<h1>1. Project Title and Authors</h1>", 1)
    css = CSS % {"draft": "  DRAFT" if draft else ""}
    page = ("<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\">"
            "<title>SplitSmart Sprint Report, Team 04 (Project 2.5)</title>"
            f"<style>{css}</style></head><body>{body}</body></html>")
    HTML_OUT.write_text(page, encoding="utf-8")

    chrome = find_chrome()
    subprocess.run([chrome, "--headless=new", "--disable-gpu", "--no-sandbox",
                    "--no-pdf-header-footer", "--allow-file-access-from-files",
                    f"--print-to-pdf={PDF_OUT}", HTML_OUT.as_uri()],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    print(f"Wrote {PDF_OUT}")
    if draft:
        print(f"DRAFT: {len(todos)} TODO item(s) left. Fill them in before submitting.")


if __name__ == "__main__":
    main()

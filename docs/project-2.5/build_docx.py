"""Builds Team04_Project2.5_Sprint_Report.docx from sprint-report.md, for Google Docs or Word.

    python3 build_docx.py

Needs Node.js with the `docx` package (npm install docx) and Google Chrome or Chromium, which
draws the burn-down chart. The text, tables and chart are the same as in the PDF from build.py.
"""
import html
import json
import re
import subprocess
import tempfile
from pathlib import Path

import build

HERE = Path(__file__).resolve().parent
SOURCE = HERE / "sprint-report.md"
OUT = HERE / "Team04_Project2.5_Sprint_Report.docx"
RENDERER = HERE / "build_docx.js"

INLINE = re.compile(r"(\*\*.+?\*\*|`[^`]+`|\*[^*\s][^*]*?\*)")
ITEM = re.compile(r"^( {4})?\* (.*)$")


def runs(text):
    """Splits markdown inline text into runs with bold, italic and code flags."""
    out = []
    for part in INLINE.split(text):
        if not part:
            continue
        if part.startswith("**") and part.endswith("**") and len(part) > 4:
            inner = runs(part[2:-2])
            for run in inner:
                run["bold"] = True
            out += inner
        elif part.startswith("`") and part.endswith("`"):
            out.append({"text": part[1:-1], "code": True})
        elif part.startswith("*") and part.endswith("*") and len(part) > 2:
            inner = runs(part[1:-1])
            for run in inner:
                run["italic"] = True
            out += inner
        else:
            out.append({"text": html.unescape(part)})
    return out


def parse(markdown):
    markdown = re.sub(r"<!--(?!\s*BURNDOWN).*?-->", "", markdown, flags=re.S)
    lines = markdown.split("\n")
    blocks, paragraph = [], []

    def flush():
        if paragraph:
            blocks.append({"type": "p", "runs": runs(" ".join(l.strip() for l in paragraph))})
            paragraph.clear()

    i = 0
    while i < len(lines):
        line, stripped = lines[i], lines[i].strip()
        if stripped == '<div class="title-page">':
            flush()
            title = {}
            i += 1
            while lines[i].strip() != "</div>":
                match = re.match(r'\s*<div class="(\w+)">(.*)</div>', lines[i])
                if match:
                    title[match.group(1)] = html.unescape(match.group(2))
                i += 1
            blocks.append({"type": "title", **title})
        elif stripped == '<div class="shots">':
            flush()
            items = []
            i += 1
            while lines[i].strip() != "</div>":
                match = re.search(r'<img src="([^"]+)"><figcaption>(.*?)</figcaption>', lines[i])
                if match:
                    items.append({"path": str(HERE / match.group(1)),
                                  "caption": html.unescape(match.group(2))})
                i += 1
            blocks.append({"type": "shots", "items": items})
        elif stripped.startswith('<div class="scrum"'):
            flush()
            blocks.append({"type": "keep_start"})
        elif stripped == "</div>":
            flush()
            blocks.append({"type": "keep_end"})
        elif stripped == "<!-- BURNDOWN -->":
            flush()
            blocks.append({"type": "chart"})
        elif re.match(r"^#{1,2} ", line):
            flush()
            match = re.match(r"^(#{1,2}) (.*?)(\s*\{: \.newpage \})?$", line)
            blocks.append({"type": "h1" if match.group(1) == "#" else "h2",
                           "runs": runs(match.group(2)), "newpage": bool(match.group(3))})
        elif stripped.startswith("|"):
            flush()
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append([c.strip() for c in lines[i].strip().strip("|").split("|")])
                i += 1
            blocks.append({"type": "table", "headerText": rows[0],
                           "header": [runs(c) for c in rows[0]],
                           "rows": [[runs(c) for c in row] for row in rows[2:]]})
            continue
        elif ITEM.match(line):
            flush()
            items = []
            while i < len(lines):
                current = lines[i]
                match = ITEM.match(current)
                if match:
                    items.append({"level": 1 if match.group(1) else 0, "text": match.group(2)})
                elif current.strip() and current.startswith(" ") and items:
                    items[-1]["text"] += " " + current.strip()
                elif not current.strip():
                    j = i + 1
                    while j < len(lines) and not lines[j].strip():
                        j += 1
                    if j < len(lines) and ITEM.match(lines[j]):
                        i = j
                        continue
                    break
                else:
                    break
                i += 1
            blocks.append({"type": "bullets", "items": [
                {"level": item["level"], "runs": runs(item["text"])} for item in items]})
            continue
        elif not stripped:
            flush()
        else:
            paragraph.append(line)
        i += 1
    flush()
    return blocks


def chart_png(markdown, path):
    """Draws the same burn-down chart as the PDF and saves it as a PNG."""
    planned = float(build.PLANNED_HOURS_ROW.search(markdown).group(1))
    remaining = [build.hours(value) for value in build.REMAINING.findall(markdown)]
    labels = [f"Scrum {i + 1}" for i in range(len(remaining))]
    review = build.REVIEW_REMAINING.search(markdown)
    if review and build.hours(review.group(1)) is not None:
        remaining.append(build.hours(review.group(1)))
        labels.append("Review")
    svg = build.burndown_svg(planned, remaining, labels).replace("<svg ", '<svg width="620" height="300" ', 1)
    page = path.with_suffix(".html")
    page.write_text('<html><body style="margin:0;background:#fff">' + svg + "</body></html>",
                    encoding="utf-8")
    subprocess.run([build.find_chrome(), "--headless=new", "--disable-gpu", "--no-sandbox",
                    "--hide-scrollbars", "--force-device-scale-factor=3", "--window-size=620,300",
                    f"--screenshot={path}", page.as_uri()],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def main():
    markdown = SOURCE.read_text(encoding="utf-8")
    with tempfile.TemporaryDirectory() as tmp:
        chart = Path(tmp) / "burndown.png"
        chart_png(markdown, chart)
        blocks = Path(tmp) / "blocks.json"
        blocks.write_text(json.dumps(parse(markdown), ensure_ascii=False), encoding="utf-8")
        subprocess.run(["node", str(RENDERER), str(blocks), str(OUT), str(chart)], check=True)
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    main()

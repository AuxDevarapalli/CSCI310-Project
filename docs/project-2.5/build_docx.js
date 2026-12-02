// Renders the blocks parsed by build_docx.py into a .docx (US Letter) that opens cleanly in
// Google Docs and Word.  Usage: node build_docx.js blocks.json out.docx burndown.png
const fs = require("fs");
const {
  AlignmentType, BorderStyle, Document, Footer, HeadingLevel, ImageRun, LevelFormat, Packer,
  PageNumber, Paragraph, ShadingType, Tab, Table, TableCell, TableRow, TabStopType, TextRun,
  WidthType,
} = require("docx");

const [, , blocksPath, outPath, chartPath] = process.argv;
const blocks = JSON.parse(fs.readFileSync(blocksPath, "utf8"));

const FONT = "Arial";
const MONO = "Courier New";
const BODY = 22; // half-points: 11 pt
const SMALL = 18; // 9 pt, for tables
const CONTENT = 9360; // 6.5 in between 1 in margins, in DXA

function textRuns(runs, opts = {}) {
  return runs.map((r) => new TextRun({
    text: r.text,
    bold: Boolean(r.bold || opts.bold),
    italics: Boolean(r.italic),
    font: r.code ? MONO : FONT,
    size: opts.size || BODY,
    color: opts.color,
  }));
}

// Column widths (DXA) for each table, picked by its header row.
function widthsFor(header) {
  const key = header.join("|");
  const known = {
    "Team member (as on Brightspace)|USC email": [4680, 4680],
    "ID|User story|Priority|SP|Source": [720, 4640, 900, 600, 2500],
    "Task|Story|Description|Est. (h)|Owner": [620, 1380, 5560, 700, 1100],
    "Member|Since last meeting|Today / next|Impediments": [1450, 2950, 2560, 2400],
    "Check|Result": [3900, 5460],
  };
  if (known[key]) return known[key];
  const each = Math.floor(CONTENT / header.length);
  return header.map((_, i) => (i === header.length - 1 ? CONTENT - each * (header.length - 1) : each));
}

const line = { style: BorderStyle.SINGLE, size: 4, color: "9E9E9E" };
const cellBorders = { top: line, bottom: line, left: line, right: line };
const none = { style: BorderStyle.NONE, size: 0, color: "FFFFFF" };
const noBorders = { top: none, bottom: none, left: none, right: none };

function table(block, keep) {
  const widths = widthsFor(block.headerText);
  const total = widths.reduce((a, b) => a + b, 0);
  const cell = (runs, i, header) => new TableCell({
    width: { size: widths[i], type: WidthType.DXA },
    borders: cellBorders,
    shading: header ? { fill: "EDEDED", type: ShadingType.CLEAR, color: "auto" } : undefined,
    margins: { top: 40, bottom: 40, left: 80, right: 80 },
    children: [new Paragraph({ keepNext: keep, children: textRuns(runs, { size: SMALL, bold: header }) })],
  });
  const rows = [new TableRow({
    tableHeader: true, cantSplit: true, children: block.header.map((c, i) => cell(c, i, true)),
  })];
  for (const row of block.rows) {
    rows.push(new TableRow({ cantSplit: true, children: row.map((c, i) => cell(c, i, false)) }));
  }
  return new Table({ width: { size: total, type: WidthType.DXA }, columnWidths: widths, rows });
}

function pngSize(path) {
  const data = fs.readFileSync(path);
  return { data, width: data.readUInt32BE(16), height: data.readUInt32BE(20) };
}

function image(path, widthPx) {
  const { data, width, height } = pngSize(path);
  return new ImageRun({
    type: "png", data,
    transformation: { width: widthPx, height: Math.round((height * widthPx) / width) },
  });
}

function shots(block) {
  const cols = 3;
  const colWidth = CONTENT / cols;
  const rows = [];
  for (let r = 0; r < block.items.length; r += cols) {
    const cells = [];
    for (let c = 0; c < cols; c++) {
      const item = block.items[r + c];
      cells.push(new TableCell({
        width: { size: colWidth, type: WidthType.DXA },
        borders: noBorders,
        margins: { top: 80, bottom: 160, left: 80, right: 80 },
        children: item ? [
          new Paragraph({ alignment: AlignmentType.CENTER, children: [image(item.path, 170)] }),
          new Paragraph({
            alignment: AlignmentType.CENTER, spacing: { before: 60 },
            children: [new TextRun({ text: item.caption, font: FONT, size: SMALL, color: "444444" })],
          }),
        ] : [new Paragraph({ children: [] })],
      }));
    }
    rows.push(new TableRow({ cantSplit: true, children: cells }));
  }
  return new Table({
    width: { size: CONTENT, type: WidthType.DXA },
    columnWidths: Array(cols).fill(colWidth),
    borders: { ...noBorders, insideHorizontal: none, insideVertical: none },
    rows,
  });
}

function centered(text, size, opts = {}) {
  return new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { before: opts.before || 0, after: opts.after || 80 },
    children: [new TextRun({ text, font: FONT, size, bold: Boolean(opts.bold), color: opts.color })],
  });
}

function titlePage(b) {
  const out = [
    centered(b.course, 24, { before: 2600, color: "555555" }),
    centered(b.name, 64, { before: 360, bold: true }),
    centered(b.doc, 34, { after: 480 }),
    centered(b.team, 26, { bold: true, after: 240 }),
  ];
  for (const author of b.authors.split(" | ")) out.push(centered(author, 22, { after: 40 }));
  const meta = b.meta.split(/<br\s*\/?>/);
  meta.forEach((text, i) => out.push(centered(text, 22, { before: i === 0 ? 480 : 0, color: "555555" })));
  out.push(new Paragraph({ pageBreakBefore: true, children: [] }));
  return out;
}

const children = [];
let keep = false; // inside a daily scrum: keep its heading, details and table together
let pendingPageBreak = false;
for (const b of blocks) {
  if (b.type === "title") {
    const page = titlePage(b);
    // The last paragraph is only a page break; let the next heading carry it instead.
    page.pop();
    children.push(...page);
    pendingPageBreak = true;
  } else if (b.type === "keep_start") {
    keep = true;
  } else if (b.type === "keep_end") {
    keep = false;
  } else if (b.type === "h1" || b.type === "h2") {
    children.push(new Paragraph({
      heading: b.type === "h1" ? HeadingLevel.HEADING_1 : HeadingLevel.HEADING_2,
      pageBreakBefore: Boolean(b.newpage || pendingPageBreak),
      children: textRuns(b.runs, { size: b.type === "h1" ? 32 : 26, bold: true }),
    }));
    pendingPageBreak = false;
  } else if (b.type === "p") {
    children.push(new Paragraph({ keepNext: keep, spacing: { after: 140, line: 276 }, children: textRuns(b.runs) }));
  } else if (b.type === "bullets") {
    for (const item of b.items) {
      children.push(new Paragraph({
        keepNext: keep,
        numbering: { reference: "bullets", level: item.level },
        spacing: { after: 60, line: 264 },
        children: textRuns(item.runs),
      }));
    }
    children.push(new Paragraph({ keepNext: keep, spacing: { after: 60 }, children: [] }));
  } else if (b.type === "table") {
    children.push(table(b, keep));
    children.push(new Paragraph({ spacing: { after: 120 }, children: [] }));
  } else if (b.type === "chart") {
    children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [image(chartPath, 600)] }));
  } else if (b.type === "shots") {
    children.push(shots(b));
  }
}

const footerText = { font: FONT, size: 16, color: "777777" };
const doc = new Document({
  creator: "Team 04",
  title: "SplitSmart Project 2.5 Sprint Report",
  styles: {
    // The footer's own paragraph style, so the page-number fields are small too.
    paragraphStyles: [{
      id: "FooterSmall", name: "Footer Small", basedOn: "Normal", quickFormat: true,
      run: { font: FONT, size: 16, color: "777777" },
    }],
    default: {
      document: { run: { font: FONT, size: BODY } },
      heading1: {
        run: { font: FONT, size: 32, bold: true, color: "1F1F1F" },
        paragraph: { spacing: { before: 360, after: 160 }, keepNext: true },
      },
      heading2: {
        run: { font: FONT, size: 26, bold: true, color: "1F1F1F" },
        paragraph: { spacing: { before: 240, after: 100 }, keepNext: true },
      },
    },
  },
  numbering: {
    config: [{
      reference: "bullets",
      levels: [
        { level: 0, format: LevelFormat.BULLET, text: "•", alignment: AlignmentType.LEFT,
          style: { paragraph: { indent: { left: 360, hanging: 260 } } } },
        { level: 1, format: LevelFormat.BULLET, text: "◦", alignment: AlignmentType.LEFT,
          style: { paragraph: { indent: { left: 760, hanging: 260 } } } },
      ],
    }],
  },
  sections: [{
    properties: {
      titlePage: true,
      page: {
        size: { width: 12240, height: 15840 },
        margin: { top: 1440, bottom: 1440, left: 1440, right: 1440 },
      },
    },
    footers: {
      first: new Footer({ children: [new Paragraph({ children: [] })] }),
      default: new Footer({
        children: [new Paragraph({
          style: "FooterSmall",
          // A right tab stop at the margin: Google Docs, Word and LibreOffice all honour it.
          tabStops: [{ type: TabStopType.RIGHT, position: CONTENT }],
          children: [
            new TextRun({ text: "Team 04, SplitSmart Sprint Report (Project 2.5)", ...footerText }),
            // Each piece in its own run, so the page-number fields keep the small size too.
            new TextRun({ children: [new Tab()], ...footerText }),
            new TextRun({ text: "Page ", ...footerText }),
            new TextRun({ children: [PageNumber.CURRENT], ...footerText }),
            new TextRun({ text: " of ", ...footerText }),
            new TextRun({ children: [PageNumber.TOTAL_PAGES], ...footerText }),
          ],
        })],
      }),
    },
    children,
  }],
});

Packer.toBuffer(doc).then((buffer) => fs.writeFileSync(outPath, buffer));

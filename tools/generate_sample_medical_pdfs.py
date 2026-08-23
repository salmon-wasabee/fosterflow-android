from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT
from reportlab.lib.pagesizes import letter
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import inch
from reportlab.platypus import (
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parents[1]
OUTPUT_DIR = ROOT / "output" / "pdf"
ASSET_DIR = ROOT / "app" / "src" / "main" / "assets" / "medical"

FOREST = colors.HexColor("#163A2B")
LEAF = colors.HexColor("#2F7A50")
AMBER = colors.HexColor("#F2C879")
MIST = colors.HexColor("#EAF3ED")
INK = colors.HexColor("#24312A")
MUTED = colors.HexColor("#68776F")


def build_record(filename: str, record: dict) -> None:
    output_path = OUTPUT_DIR / filename
    doc = SimpleDocTemplate(
        str(output_path),
        pagesize=letter,
        rightMargin=0.65 * inch,
        leftMargin=0.65 * inch,
        topMargin=0.55 * inch,
        bottomMargin=0.55 * inch,
        title=record["title"],
        author="FosterFlow Demo",
        subject="Fictional sample veterinary record",
    )

    styles = getSampleStyleSheet()
    title = ParagraphStyle(
        "RecordTitle",
        parent=styles["Title"],
        fontName="Helvetica-Bold",
        fontSize=22,
        leading=26,
        textColor=FOREST,
        alignment=TA_LEFT,
        spaceAfter=6,
    )
    subtitle = ParagraphStyle(
        "RecordSubtitle",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=10,
        leading=13,
        textColor=LEAF,
        spaceAfter=12,
    )
    heading = ParagraphStyle(
        "SectionHeading",
        parent=styles["Heading2"],
        fontName="Helvetica-Bold",
        fontSize=11,
        leading=14,
        textColor=FOREST,
        spaceBefore=8,
        spaceAfter=5,
    )
    body = ParagraphStyle(
        "Body",
        parent=styles["BodyText"],
        fontName="Helvetica",
        fontSize=9.5,
        leading=14,
        textColor=INK,
        spaceAfter=5,
    )
    stamp = ParagraphStyle(
        "DemoStamp",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=10,
        leading=13,
        textColor=colors.HexColor("#8A4D00"),
        alignment=TA_CENTER,
    )
    footer = ParagraphStyle(
        "Footer",
        parent=styles["Normal"],
        fontName="Helvetica",
        fontSize=7.5,
        leading=10,
        textColor=MUTED,
        alignment=TA_CENTER,
    )

    story = [
        Table(
            [[Paragraph("FosterFlow", title), Paragraph("FICTIONAL DEMO RECORD", stamp)]],
            colWidths=[4.5 * inch, 2.0 * inch],
            style=TableStyle(
                [
                    ("BACKGROUND", (1, 0), (1, 0), AMBER),
                    ("BOX", (1, 0), (1, 0), 0.8, colors.HexColor("#C48B32")),
                    ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
                    ("LEFTPADDING", (0, 0), (0, 0), 0),
                    ("RIGHTPADDING", (0, 0), (0, 0), 8),
                    ("TOPPADDING", (1, 0), (1, 0), 8),
                    ("BOTTOMPADDING", (1, 0), (1, 0), 8),
                ]
            ),
        ),
        Paragraph(record["title"], subtitle),
        Table(
            [
                ["Pet", record["pet"], "Record ID", record["record_id"]],
                ["Breed", record["breed"], "Date", record["date"]],
                ["Clinic", "Bay City Rescue Veterinary Team (Fictional)", "Status", record["status"]],
            ],
            colWidths=[0.72 * inch, 2.38 * inch, 0.78 * inch, 2.62 * inch],
            style=TableStyle(
                [
                    ("BACKGROUND", (0, 0), (-1, -1), MIST),
                    ("TEXTCOLOR", (0, 0), (-1, -1), INK),
                    ("FONTNAME", (0, 0), (-1, -1), "Helvetica"),
                    ("FONTNAME", (0, 0), (0, -1), "Helvetica-Bold"),
                    ("FONTNAME", (2, 0), (2, -1), "Helvetica-Bold"),
                    ("FONTSIZE", (0, 0), (-1, -1), 8.5),
                    ("GRID", (0, 0), (-1, -1), 0.35, colors.HexColor("#C6D8CD")),
                    ("VALIGN", (0, 0), (-1, -1), "TOP"),
                    ("TOPPADDING", (0, 0), (-1, -1), 7),
                    ("BOTTOMPADDING", (0, 0), (-1, -1), 7),
                ]
            ),
        ),
        Spacer(1, 8),
    ]

    for section_title, paragraphs in record["sections"]:
        story.append(Paragraph(section_title, heading))
        for paragraph in paragraphs:
            story.append(Paragraph(paragraph, body))

    story.extend(
        [
            Spacer(1, 12),
            Table(
                [[Paragraph("DEMO ONLY - Not veterinary advice and not a record for a real animal.", stamp)]],
                colWidths=[6.5 * inch],
                style=TableStyle(
                    [
                        ("BACKGROUND", (0, 0), (-1, -1), colors.HexColor("#FFF1D7")),
                        ("BOX", (0, 0), (-1, -1), 0.8, AMBER),
                        ("TOPPADDING", (0, 0), (-1, -1), 8),
                        ("BOTTOMPADDING", (0, 0), (-1, -1), 8),
                    ]
                ),
            ),
            Spacer(1, 10),
            Paragraph(
                "Generated for the FosterFlow hackathon prototype. All names, clinics, findings, and treatment details are fictional.",
                footer,
            ),
        ]
    )

    doc.build(story)
    (ASSET_DIR / filename).write_bytes(output_path.read_bytes())


def main() -> None:
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    ASSET_DIR.mkdir(parents=True, exist_ok=True)
    records = [
        (
            "luna_medication_plan.pdf",
            {
                "title": "Medication and Foster Care Plan",
                "pet": "Luna",
                "breed": "German Shepherd",
                "record_id": "DEMO-LUNA-2026-08",
                "date": "Aug 20, 2026",
                "status": "CURRENT",
                "sections": [
                    ("Reason for plan", ["Sample ongoing-care plan for a foster placement. Luna is comfortable and active in this fictional record."]),
                    ("Demo medication schedule", ["DemoRx tablet: give one labeled dose with the evening meal. This product and schedule are fictional and must not be used for a real animal."]),
                    ("Foster observations", ["Record appetite, energy, and any missed demo doses in the FosterFlow conversation. Contact the fictional shelter team before changing the plan."]),
                    ("Follow-up", ["Fictional recheck due Sep 3, 2026. Transport requested from the foster network."]),
                ],
            },
        ),
        (
            "pepper_wellness_summary.pdf",
            {
                "title": "Wellness and Preventive Care Summary",
                "pet": "Pepper",
                "breed": "Chihuahua mix",
                "record_id": "DEMO-PEPPER-2026-07",
                "date": "Jul 28, 2026",
                "status": "DUE",
                "sections": [
                    ("Sample exam summary", ["Bright, responsive, and comfortable during the fictional intake exam. A quiet adult-only foster home remains the recommended environment."]),
                    ("Preventive care", ["Demo vaccination booster marked due in 30 days. Parasite screen marked complete for demonstration purposes."]),
                    ("Handling notes", ["Use slow introductions and allow Pepper to choose contact. Send routine check-ins through the in-app shelter conversation."]),
                    ("Follow-up", ["Fictional wellness appointment due Aug 28, 2026."]),
                ],
            },
        ),
        (
            "milo_intake_exam.pdf",
            {
                "title": "Rescue Intake Examination",
                "pet": "Milo",
                "breed": "Terrier mix",
                "record_id": "DEMO-MILO-2026-08",
                "date": "Aug 21, 2026",
                "status": "COMPLETED",
                "sections": [
                    ("Sample intake findings", ["Alert, playful, and social during the fictional intake. No special medical support is recorded for this demo placement."]),
                    ("Care notes", ["Standard meals, daily enrichment, and gradual introductions to resident animals are recommended in this fictional profile."]),
                    ("Completed items", ["Demo identification scan, routine visual exam, and foster-readiness review marked complete."]),
                    ("Next step", ["Coordinator may use FosterFlow matching to locate an available compatible home."]),
                ],
            },
        ),
    ]
    for filename, record in records:
        build_record(filename, record)


if __name__ == "__main__":
    main()

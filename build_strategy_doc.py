from __future__ import annotations

from datetime import date
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_CELL_VERTICAL_ALIGNMENT, WD_ROW_HEIGHT_RULE, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn
from docx.shared import Inches, Pt, RGBColor


OUT = Path(r"C:\Users\Eric\Documents\ChatGPT\App SAMP\Strategie_app_Proust_Android.docx")

NAVY = "243449"
INK = "2C2A27"
BLUE = "446A78"
GOLD = "A8783B"
PALE = "F4F1EB"
PALE_BLUE = "EAF0F2"
PALE_GOLD = "F6EFE5"
MUTED = "6E6A64"
WHITE = "FFFFFF"
LIGHT_BORDER = "D8D4CC"
RISK = "8B4A45"
GREEN = "496B5B"


def rgb(hex_value: str) -> RGBColor:
    return RGBColor.from_string(hex_value)


def set_cell_shading(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(cell, top=100, start=120, bottom=100, end=120) -> None:
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for m, v in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn(f"w:{m}"))
        if node is None:
            node = OxmlElement(f"w:{m}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(v))
        node.set(qn("w:type"), "dxa")


def set_cell_border(cell, **kwargs) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    borders = tc_pr.first_child_found_in("w:tcBorders")
    if borders is None:
        borders = OxmlElement("w:tcBorders")
        tc_pr.append(borders)
    for edge in ("top", "start", "bottom", "end", "insideH", "insideV"):
        if edge not in kwargs:
            continue
        tag = f"w:{edge}"
        element = borders.find(qn(tag))
        if element is None:
            element = OxmlElement(tag)
            borders.append(element)
        for key in ("val", "sz", "space", "color"):
            if key in kwargs[edge]:
                element.set(qn(f"w:{key}"), str(kwargs[edge][key]))


def set_repeat_table_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def set_table_geometry(table, widths_dxa: list[int], indent_dxa: int = 120) -> None:
    total = sum(widths_dxa)
    table.autofit = False
    table.alignment = WD_TABLE_ALIGNMENT.LEFT
    tbl_pr = table._tbl.tblPr
    tbl_w = tbl_pr.find(qn("w:tblW"))
    if tbl_w is None:
        tbl_w = OxmlElement("w:tblW")
        tbl_pr.append(tbl_w)
    tbl_w.set(qn("w:w"), str(total))
    tbl_w.set(qn("w:type"), "dxa")
    tbl_layout = tbl_pr.find(qn("w:tblLayout"))
    if tbl_layout is None:
        tbl_layout = OxmlElement("w:tblLayout")
        tbl_pr.append(tbl_layout)
    tbl_layout.set(qn("w:type"), "fixed")
    tbl_ind = tbl_pr.find(qn("w:tblInd"))
    if tbl_ind is None:
        tbl_ind = OxmlElement("w:tblInd")
        tbl_pr.append(tbl_ind)
    tbl_ind.set(qn("w:w"), str(indent_dxa))
    tbl_ind.set(qn("w:type"), "dxa")

    grid = table._tbl.tblGrid
    for child in list(grid):
        grid.remove(child)
    for width in widths_dxa:
        col = OxmlElement("w:gridCol")
        col.set(qn("w:w"), str(width))
        grid.append(col)

    for row in table.rows:
        for idx, cell in enumerate(row.cells):
            tc_pr = cell._tc.get_or_add_tcPr()
            tc_w = tc_pr.find(qn("w:tcW"))
            if tc_w is None:
                tc_w = OxmlElement("w:tcW")
                tc_pr.append(tc_w)
            tc_w.set(qn("w:w"), str(widths_dxa[idx]))
            tc_w.set(qn("w:type"), "dxa")
            cell.width = Inches(widths_dxa[idx] / 1440)
            set_cell_margins(cell)


def no_split(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    cant_split = OxmlElement("w:cantSplit")
    tr_pr.append(cant_split)


def set_keep_with_next(paragraph, value=True) -> None:
    paragraph.paragraph_format.keep_with_next = value


def set_run_font(run, name="Calibri", size=None, color=INK, bold=None, italic=None, all_caps=False):
    run.font.name = name
    run._element.get_or_add_rPr().rFonts.set(qn("w:ascii"), name)
    run._element.get_or_add_rPr().rFonts.set(qn("w:hAnsi"), name)
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), name)
    if size is not None:
        run.font.size = Pt(size)
    if color:
        run.font.color.rgb = rgb(color)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic
    run.font.all_caps = all_caps


def add_hyperlink(paragraph, text: str, url: str, color=BLUE):
    part = paragraph.part
    r_id = part.relate_to(url, "http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink", is_external=True)
    hyperlink = OxmlElement("w:hyperlink")
    hyperlink.set(qn("r:id"), r_id)
    new_run = OxmlElement("w:r")
    r_pr = OxmlElement("w:rPr")
    r_fonts = OxmlElement("w:rFonts")
    r_fonts.set(qn("w:ascii"), "Calibri")
    r_fonts.set(qn("w:hAnsi"), "Calibri")
    r_pr.append(r_fonts)
    c = OxmlElement("w:color")
    c.set(qn("w:val"), color)
    r_pr.append(c)
    underline = OxmlElement("w:u")
    underline.set(qn("w:val"), "single")
    r_pr.append(underline)
    new_run.append(r_pr)
    t = OxmlElement("w:t")
    t.text = text
    new_run.append(t)
    hyperlink.append(new_run)
    paragraph._p.append(hyperlink)
    return hyperlink


def add_page_field(paragraph) -> None:
    run = paragraph.add_run()
    fld_char1 = OxmlElement("w:fldChar")
    fld_char1.set(qn("w:fldCharType"), "begin")
    instr_text = OxmlElement("w:instrText")
    instr_text.set(qn("xml:space"), "preserve")
    instr_text.text = " PAGE "
    fld_char2 = OxmlElement("w:fldChar")
    fld_char2.set(qn("w:fldCharType"), "end")
    run._r.extend([fld_char1, instr_text, fld_char2])


def add_toc_field(paragraph) -> None:
    run = paragraph.add_run()
    begin = OxmlElement("w:fldChar")
    begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = ' TOC \\o "1-3" \\h \\z \\u '
    separate = OxmlElement("w:fldChar")
    separate.set(qn("w:fldCharType"), "separate")
    text = OxmlElement("w:t")
    text.text = "Sommaire interactif - mettre à jour le champ dans Word si nécessaire."
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    run._r.extend([begin, instr, separate, text, end])


def setup_numbering(doc: Document) -> tuple[int, int]:
    numbering = doc.part.numbering_part.element
    used_abs = [int(x.get(qn("w:abstractNumId"))) for x in numbering.findall(qn("w:abstractNum"))]
    used_num = [int(x.get(qn("w:numId"))) for x in numbering.findall(qn("w:num"))]
    next_abs = max(used_abs, default=0) + 1
    next_num = max(used_num, default=0) + 1

    def make_abstract(abs_id: int, fmt: str, text: str, left=540, hanging=280):
        abstract = OxmlElement("w:abstractNum")
        abstract.set(qn("w:abstractNumId"), str(abs_id))
        multi = OxmlElement("w:multiLevelType")
        multi.set(qn("w:val"), "singleLevel")
        abstract.append(multi)
        lvl = OxmlElement("w:lvl")
        lvl.set(qn("w:ilvl"), "0")
        start = OxmlElement("w:start")
        start.set(qn("w:val"), "1")
        num_fmt = OxmlElement("w:numFmt")
        num_fmt.set(qn("w:val"), fmt)
        lvl_text = OxmlElement("w:lvlText")
        lvl_text.set(qn("w:val"), text)
        jc = OxmlElement("w:lvlJc")
        jc.set(qn("w:val"), "left")
        p_pr = OxmlElement("w:pPr")
        tabs = OxmlElement("w:tabs")
        tab = OxmlElement("w:tab")
        tab.set(qn("w:val"), "num")
        tab.set(qn("w:pos"), str(left))
        tabs.append(tab)
        ind = OxmlElement("w:ind")
        ind.set(qn("w:left"), str(left))
        ind.set(qn("w:hanging"), str(hanging))
        spacing = OxmlElement("w:spacing")
        spacing.set(qn("w:after"), "80")
        spacing.set(qn("w:line"), "290")
        spacing.set(qn("w:lineRule"), "auto")
        p_pr.extend([tabs, ind, spacing])
        lvl.extend([start, num_fmt, lvl_text, jc, p_pr])
        abstract.append(lvl)
        numbering.append(abstract)

    def make_num(num_id: int, abs_id: int):
        num = OxmlElement("w:num")
        num.set(qn("w:numId"), str(num_id))
        aid = OxmlElement("w:abstractNumId")
        aid.set(qn("w:val"), str(abs_id))
        num.append(aid)
        numbering.append(num)

    make_abstract(next_abs, "bullet", "•")
    make_num(next_num, next_abs)
    make_abstract(next_abs + 1, "decimal", "%1.", left=540, hanging=280)
    make_num(next_num + 1, next_abs + 1)
    return next_num, next_num + 1


def attach_numbering(paragraph, num_id: int):
    p_pr = paragraph._p.get_or_add_pPr()
    num_pr = p_pr.find(qn("w:numPr"))
    if num_pr is None:
        num_pr = OxmlElement("w:numPr")
        p_pr.append(num_pr)
    ilvl = OxmlElement("w:ilvl")
    ilvl.set(qn("w:val"), "0")
    num_id_el = OxmlElement("w:numId")
    num_id_el.set(qn("w:val"), str(num_id))
    num_pr.extend([ilvl, num_id_el])


def restart_numbering(doc: Document, base_num_id: int) -> int:
    """Create a fresh numbering instance that reuses the same abstract definition."""
    numbering = doc.part.numbering_part.element
    base = None
    for node in numbering.findall(qn("w:num")):
        if int(node.get(qn("w:numId"))) == base_num_id:
            base = node
            break
    if base is None:
        raise ValueError(f"Unknown numbering id: {base_num_id}")
    abstract = base.find(qn("w:abstractNumId"))
    abstract_id = abstract.get(qn("w:val"))
    used = [int(x.get(qn("w:numId"))) for x in numbering.findall(qn("w:num"))]
    new_id = max(used, default=0) + 1
    num = OxmlElement("w:num")
    num.set(qn("w:numId"), str(new_id))
    aid = OxmlElement("w:abstractNumId")
    aid.set(qn("w:val"), abstract_id)
    num.append(aid)
    numbering.append(num)
    return new_id


def add_bullet(doc, text: str, bullet_num_id: int):
    p = doc.add_paragraph(style="Normal")
    attach_numbering(p, bullet_num_id)
    p.paragraph_format.left_indent = Inches(0.375)
    p.paragraph_format.first_line_indent = Inches(-0.194)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.208
    p.add_run(text)
    return p


def add_number(doc, text: str, number_num_id: int):
    p = doc.add_paragraph(style="Normal")
    attach_numbering(p, number_num_id)
    p.paragraph_format.left_indent = Inches(0.375)
    p.paragraph_format.first_line_indent = Inches(-0.194)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.208
    p.add_run(text)
    return p


def add_paragraph(doc, text: str, *, bold_lead: str | None = None, italic=False, align=None, after=8, keep=False):
    p = doc.add_paragraph(style="Normal")
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(after)
    p.paragraph_format.line_spacing = 1.333
    if keep:
        p.paragraph_format.keep_with_next = True
    if bold_lead and text.startswith(bold_lead):
        r1 = p.add_run(bold_lead)
        r1.bold = True
        p.add_run(text[len(bold_lead):])
    else:
        r = p.add_run(text)
        r.italic = italic
    return p


def add_heading(doc, text: str, level=1):
    p = doc.add_paragraph(text, style=f"Heading {level}")
    p.paragraph_format.keep_with_next = True
    return p


def add_kicker(doc, text: str):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(8)
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    r = p.add_run(text.upper())
    set_run_font(r, size=9.5, color=GOLD, bold=True, all_caps=True)
    return p


def add_callout(doc, label: str, text: str, fill=PALE_BLUE, accent=BLUE):
    table = doc.add_table(rows=1, cols=1)
    set_table_geometry(table, [9360], indent_dxa=120)
    set_repeat_table_header(table.rows[0])
    cell = table.cell(0, 0)
    set_cell_shading(cell, fill)
    set_cell_border(cell,
                    top={"val": "single", "sz": "6", "color": accent},
                    bottom={"val": "single", "sz": "6", "color": accent},
                    start={"val": "single", "sz": "18", "color": accent},
                    end={"val": "single", "sz": "6", "color": accent})
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(3)
    p.paragraph_format.line_spacing = 1.15
    r = p.add_run(label.upper())
    set_run_font(r, size=9.5, color=accent, bold=True)
    p2 = cell.add_paragraph()
    p2.paragraph_format.space_after = Pt(0)
    p2.paragraph_format.line_spacing = 1.2
    p2.add_run(text)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return table


def add_table(doc, headers: list[str], rows: list[list[str]], widths_dxa: list[int], header_fill=NAVY):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    set_table_geometry(table, widths_dxa, indent_dxa=120)
    hdr = table.rows[0]
    set_repeat_table_header(hdr)
    for i, text in enumerate(headers):
        cell = hdr.cells[i]
        set_cell_shading(cell, header_fill)
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
        p = cell.paragraphs[0]
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 1.0
        r = p.add_run(text)
        set_run_font(r, size=9.5, color=WHITE, bold=True)
    for ridx, row_data in enumerate(rows):
        row = table.add_row()
        no_split(row)
        for i, text in enumerate(row_data):
            cell = row.cells[i]
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.TOP
            if ridx % 2 == 1:
                set_cell_shading(cell, "FAF9F7")
            p = cell.paragraphs[0]
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.08
            r = p.add_run(text)
            set_run_font(r, size=9.2, color=INK)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return table


def style_document(doc: Document):
    section = doc.sections[0]
    # Named format override: A4 portrait is mandatory for this French deliverable.
    # Side margins preserve a 6.5 in / 9360 DXA content grid for deterministic tables.
    section.page_width = Inches(8.2677165354)
    section.page_height = Inches(11.692913386)
    section.top_margin = Inches(0.85)
    section.bottom_margin = Inches(0.85)
    section.left_margin = Inches(0.8838582677)
    section.right_margin = Inches(0.8838582677)
    section.header_distance = Inches(0.40)
    section.footer_distance = Inches(0.45)
    section.different_first_page_header_footer = True

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Calibri"
    normal._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    normal._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    normal.font.size = Pt(11)
    normal.font.color.rgb = rgb(INK)
    normal.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    normal.paragraph_format.space_before = Pt(0)
    normal.paragraph_format.space_after = Pt(8)
    normal.paragraph_format.line_spacing = 1.333

    title = styles["Title"]
    title.font.name = "Calibri"
    title._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    title._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    title.font.size = Pt(30)
    title.font.bold = True
    title.font.color.rgb = rgb(NAVY)
    title.paragraph_format.space_before = Pt(0)
    title.paragraph_format.space_after = Pt(8)
    title.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER

    subtitle = styles["Subtitle"]
    subtitle.font.name = "Calibri"
    subtitle._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    subtitle._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    subtitle.font.size = Pt(15)
    subtitle.font.italic = False
    subtitle.font.color.rgb = rgb(BLUE)
    subtitle.paragraph_format.space_after = Pt(8)
    subtitle.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER

    h1 = styles["Heading 1"]
    h1.font.name = "Calibri"
    h1._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    h1._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    h1.font.size = Pt(16)
    h1.font.bold = True
    h1.font.color.rgb = rgb(NAVY)
    h1.paragraph_format.space_before = Pt(18)
    h1.paragraph_format.space_after = Pt(10)
    h1.paragraph_format.keep_with_next = True

    h2 = styles["Heading 2"]
    h2.font.name = "Calibri"
    h2._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    h2._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    h2.font.size = Pt(13)
    h2.font.bold = True
    h2.font.color.rgb = rgb(BLUE)
    h2.paragraph_format.space_before = Pt(12)
    h2.paragraph_format.space_after = Pt(6)
    h2.paragraph_format.keep_with_next = True

    h3 = styles["Heading 3"]
    h3.font.name = "Calibri"
    h3._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    h3._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    h3.font.size = Pt(12)
    h3.font.bold = True
    h3.font.color.rgb = rgb(BLUE)
    h3.paragraph_format.space_before = Pt(8)
    h3.paragraph_format.space_after = Pt(4)
    h3.paragraph_format.keep_with_next = True

    for sname in ("Normal", "Title", "Subtitle", "Heading 1", "Heading 2", "Heading 3"):
        styles[sname].paragraph_format.widow_control = True


def set_headers_footers(doc: Document):
    section = doc.sections[0]
    header = section.header
    p = header.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_after = Pt(0)
    r = p.add_run("STRATÉGIE PRODUIT & TECHNIQUE  |  PROUST SUR ANDROID")
    set_run_font(r, size=8.5, color=MUTED, bold=True)
    p_pr = p._p.get_or_add_pPr()
    p_bdr = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), "4")
    bottom.set(qn("w:space"), "5")
    bottom.set(qn("w:color"), LIGHT_BORDER)
    p_bdr.append(bottom)
    p_pr.append(p_bdr)

    first_header = section.first_page_header
    first_header.paragraphs[0].text = ""

    footer = section.footer
    p = footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    p.paragraph_format.space_before = Pt(0)
    r = p.add_run("30 août 2026   •   ")
    set_run_font(r, size=8.5, color=MUTED)
    add_page_field(p)

    first_footer = section.first_page_footer
    fp = first_footer.paragraphs[0]
    fp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = fp.add_run("Document de cadrage — version 1.0")
    set_run_font(r, size=8.5, color=MUTED)


def build():
    doc = Document()
    style_document(doc)
    set_headers_footers(doc)
    bullet_num_id, number_num_id = setup_numbering(doc)

    doc.core_properties.title = "Stratégie de développement — application Proust pour Android"
    doc.core_properties.subject = "Architecture, typographie, navigation, recherche et pilotage multi-agents"
    doc.core_properties.author = "Codex"
    doc.core_properties.keywords = "Proust, Android, typographie, Compose, StaticLayout, recherche, multi-agents"
    doc.core_properties.comments = "Version initiale de stratégie."

    # Cover — editorial_cover pattern.
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(80)
    add_kicker(doc, "Document de stratégie")
    title = doc.add_paragraph("Lire Proust sur Android", style="Title")
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    subtitle = doc.add_paragraph("Une application de lecture littéraire où la qualité typographique devient la fonctionnalité principale", style="Subtitle")
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(16)
    p.paragraph_format.space_after = Pt(40)
    r = p.add_run("Architecture  •  Rendu du texte  •  Navigation  •  Recherche  •  Pilotage multi-agents")
    set_run_font(r, size=10.5, color=GOLD, bold=True)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(58)
    p.paragraph_format.space_after = Pt(4)
    r = p.add_run("30 août 2026")
    set_run_font(r, size=11.5, color=NAVY, bold=True)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("Périmètre initial : Android • Lecture hors ligne • Texte intégral")
    set_run_font(r, size=9.5, color=MUTED, italic=True)
    doc.add_page_break()

    add_heading(doc, "Sommaire", 1)
    p = doc.add_paragraph()
    add_toc_field(p)
    add_paragraph(doc, "Le sommaire est un champ Word interactif. Dans certaines versions de Word, il peut être nécessaire de cliquer dans le sommaire puis de choisir « Mettre à jour le champ ».", italic=True, after=12)
    doc.add_page_break()

    add_heading(doc, "1. Résumé exécutif", 1)
    add_callout(doc, "Recommandation", "Développer une application Android native en Kotlin, avec Jetpack Compose pour l’interface et une surface de lecture Compose soigneusement instrumentée. Durant un laboratoire typographique de deux à trois semaines, comparer cette surface à un prototype fondé sur TextView/StaticLayout. Ne conserver le composant spécialisé que si les mesures et les essais physiques démontrent un bénéfice net. Embarquer le corpus et l’index afin que lecture et recherche restent entièrement hors ligne.")
    add_paragraph(doc, "Le produit ne doit pas être conçu comme une liseuse générique à laquelle on aurait ajouté Proust. Il doit être pensé autour d’une œuvre très longue, de phrases étendues, d’une ponctuation riche et d’un besoin de repérage inhabituel. L’avantage concurrentiel sera la combinaison d’un confort typographique mesurable, d’une navigation sans rupture et d’une recherche qui ramène toujours à un passage stable et partageable.")
    add_paragraph(doc, "La qualité visuelle recherchée — des contours de lettres légèrement adoucis, sans effet de pixels agressif — existe déjà dans le moteur Android sous la forme d’anticrénelage et de positionnement sous-pixel. Il faut l’exploiter proprement avec une fonte conçue pour l’écran, une taille optique adaptée, des couleurs moins dures que le noir pur sur blanc pur, et une composition de paragraphe de haute qualité. Un flou ou un dégradé appliqué après rendu est déconseillé : il fragilise le contraste, la sélection, l’accessibilité et la stabilité entre appareils.")
    add_paragraph(doc, "Le chantier sera piloté par un orchestrateur unique — moi-même — responsable des décisions, de l’intégration et des critères de sortie. Les modèles Terra recevront les lots d’implémentation bien spécifiés ; Luna traitera les opérations nombreuses et répétitives ; les arbitrages d’architecture, les défauts ambigus et la validation finale resteront au niveau Sol. Aucun résultat d’agent ne sera intégré sans preuve de test et revue croisée.")

    add_heading(doc, "Décisions proposées dès le départ", 2)
    for item in [
        "Application native Android ; minSdk 26 recommandé afin de garantir les fontes variables, avec réexamen si la cible commerciale exige des appareils plus anciens.",
        "Lecture hors ligne ; corpus, métadonnées et index livrés avec l’application ou téléchargés comme paquet signé et versionné.",
        "Literata variable comme candidate principale, Source Serif 4 comme candidate de comparaison ; licence et fichiers de fonte embarqués dans le dépôt.",
        "Défilement continu comme mode principal ; pagination éventuelle en phase ultérieure, car elle augmente fortement la complexité de mise en page et de reprise de position.",
        "Room + FTS4 comme socle de recherche au lancement ; AppSearch évalué seulement si les benchmarks montrent un avantage décisif ou si plusieurs collections doivent être indexées.",
        "Une édition source explicitement identifiée, sans mélange silencieux de versions ; provenance et corrections conservées dans un manifeste éditorial."
    ]:
        add_bullet(doc, item, bullet_num_id)

    add_heading(doc, "2. Vision produit et principes", 1)
    add_heading(doc, "2.1 Promesse", 2)
    add_paragraph(doc, "Offrir la manière la plus calme, la plus précise et la plus belle de lire À la recherche du temps perdu sur un écran Android, sans sacrifier la vitesse d’accès à un passage ni la fidélité du texte.")
    add_heading(doc, "2.2 Principes non négociables", 2)
    principles = [
        ("Le texte avant l’interface.", "Les commandes se retirent pendant la lecture ; chaque choix visuel est évalué sur une page dense, et non sur un écran de démonstration."),
        ("Fidélité éditoriale.", "Les apostrophes, espaces insécables, italiques, guillemets, tirets, capitales et divisions de l’édition choisie sont conservés."),
        ("Reprise exacte.", "L’utilisateur retrouve un ancrage textuel stable, même après un changement de taille de police ; la position n’est jamais stockée comme un simple nombre de pixels."),
        ("Offline d’abord.", "La lecture, les signets et la recherche fonctionnent sans compte ni réseau. Une synchronisation future reste possible mais n’est pas structurante pour le MVP."),
        ("Accessibilité native.", "Le lecteur respecte l’échelle de texte Android, TalkBack, les contrastes et les zones tactiles ; les préférences typographiques complètent le système sans le contourner."),
        ("Mesurer avant de spécialiser.", "Tout moteur de rendu maison doit prouver son gain face au composant Compose standard sur un corpus et un parc d’appareils définis.")
    ]
    for lead, rest in principles:
        add_paragraph(doc, lead + " " + rest, bold_lead=lead)

    add_heading(doc, "2.3 Périmètre du premier produit", 2)
    add_table(doc,
              ["Dans le MVP", "Après validation du MVP"],
              [
                  ["Texte intégral, sommaire hiérarchique, reprise de lecture, réglages typographiques, thèmes clair/sépia/sombre.", "Annotations synchronisées, partage de citations sous forme d’image, audio, appareil iOS."],
                  ["Recherche hors ligne : mot, préfixe, expression exacte, filtres par volume, extraits contextualisés.", "Recherche floue, lemmatisation française, index des personnages et lieux, parcours thématiques."],
                  ["Signets, historique de navigation, liens profonds stables et indication de progression par volume et œuvre.", "Comparaison d’éditions, fac-similés Gallica alignés, appareil critique et variantes."],
              ], [4680, 4680], header_fill=NAVY)

    add_heading(doc, "3. Corpus, édition et droits", 1)
    add_paragraph(doc, "Le texte n’est pas un simple fichier de contenu : il est une dépendance produit versionnée. Le premier choix éditorial doit précéder l’indexation et la création des ancrages, car tout changement ultérieur peut déplacer les résultats de recherche, les signets et les citations.")
    add_heading(doc, "3.1 Source recommandée", 2)
    add_paragraph(doc, "Partir d’une édition historique clairement identifiée disponible dans Gallica, en privilégiant les fichiers EPUB proposés par la Bibliothèque nationale de France et les fac-similés comme autorité de contrôle. Wikisource peut accélérer la préparation lorsque ses pages sont relues ou validées, mais ne doit pas devenir une source invisible : chaque fragment importé porte son origine, l’édition, le volume, l’identifiant de page ou de fichier et le niveau de validation.")
    add_callout(doc, "Point juridique", "Proust est un auteur du domaine public selon la règle générale présentée par la BnF, mais une édition moderne, sa préface, ses notes, sa ponctuation révisée, sa traduction ou son appareil critique peuvent rester protégés. Avant publication sur le Play Store, faire valider le paquet éditorial précis et les conditions de réutilisation des fichiers sources. Cette revue doit couvrir particulièrement les volumes publiés à titre posthume et toute correction contemporaine.", fill=PALE_GOLD, accent=GOLD)
    add_heading(doc, "3.2 Chaîne éditoriale", 2)
    list_num_id = restart_numbering(doc, number_num_id)
    for step in [
        "Acquérir les sources et conserver leurs empreintes SHA-256, leurs licences/conditions et leurs URL dans un manifeste.",
        "Convertir vers un format canonique intermédiaire — JSON structuré ou TEI simplifié — sans normaliser destructivement la typographie.",
        "Attribuer des identifiants stables : édition, volume, partie, chapitre, paragraphe et fragment de secours.",
        "Produire séparément une forme d’affichage fidèle et une forme normalisée pour la recherche (NFC, apostrophes harmonisées, casse et diacritiques gérés selon la requête).",
        "Contrôler automatiquement les caractères inconnus, les espaces, les italiques, les doublons et les ruptures ; effectuer ensuite une revue humaine par échantillonnage contre les fac-similés.",
        "Générer le paquet SQLite/asset, son index FTS, un rapport de qualité et une version sémantique du corpus."
    ]:
        add_number(doc, step, list_num_id)

    add_heading(doc, "4. Options techniques", 1)
    add_heading(doc, "4.1 Matrice de décision", 2)
    add_paragraph(doc, "Les notes sont orientatives (1 = faible, 5 = excellent). Le critère le plus lourd est la maîtrise du texte ; la vitesse de livraison ne doit pas masquer un coût durable de qualité ou de maintenance.")
    add_table(doc,
              ["Option", "Typographie", "Android natif", "Vitesse MVP", "Risque", "Verdict"],
              [
                  ["Kotlin + Compose", "4/5", "5/5", "5/5", "Faible à modéré", "Socle recommandé"],
                  ["Compose + surface StaticLayout", "5/5 potentiel", "5/5", "3/5", "Modéré", "Option conditionnelle après spike"],
                  ["Views / TextView partout", "5/5", "5/5", "3/5", "Dette UI", "Bon témoin, pas le socle"],
                  ["WebView HTML/CSS", "4/5", "2/5", "4/5", "Variabilité Chromium", "Prototype, pas recommandation"],
                  ["Flutter / moteur tiers", "3/5", "2/5", "3/5", "Couche de rendu supplémentaire", "À réserver au multi-plateforme immédiat"],
              ], [2500, 1200, 1200, 1200, 1400, 1860], header_fill=NAVY)

    add_heading(doc, "4.2 Kotlin et Jetpack Compose", 2)
    add_paragraph(doc, "Compose est le meilleur point de départ : architecture moderne, état observable, navigation, accessibilité et adaptation aux tailles d’écran. Il prend désormais en charge les fontes variables, les règles de coupure de ligne et l’hyphénation. Le lecteur peut donc être construit sans composant exotique, puis optimisé à partir de preuves. La contrainte est de ne jamais envoyer un volume entier dans un unique composable Text : le contenu doit être découpé en blocs stables et virtualisés.")
    add_heading(doc, "4.3 TextView / StaticLayout spécialisé", 2)
    add_paragraph(doc, "StaticLayout est le moteur Android prévu pour mettre en page du texte statique dans un composant personnalisé. Il permet de définir explicitement la stratégie de coupure, la fréquence d’hyphénation, la justification, les métriques et le TextPaint. Il est le meilleur plan B si Compose ne donne pas le contrôle ou la performance attendus. Son coût : davantage de code pour la sélection, TalkBack, les liens, les surlignages, le défilement, la mesure et les changements de configuration.")
    add_heading(doc, "4.4 WebView et HTML/CSS", 2)
    add_paragraph(doc, "Le WebView offre une composition éditoriale familière, la césure CSS, les ligatures et une bonne portabilité du contenu. Mais son comportement dépend de la version de Chromium, la sélection et l’accessibilité s’intègrent moins naturellement à l’application, et la reprise de position entre changements de réglages devient plus délicate. Il constitue un témoin utile pendant le laboratoire, pas le choix principal.")
    add_heading(doc, "4.5 Approches multi-plateformes", 2)
    add_paragraph(doc, "Kotlin Multiplatform pourra partager ultérieurement le modèle éditorial, les requêtes, la synchronisation et une partie de la logique avec iOS, tout en gardant une surface de lecture native par plateforme. Flutter n’est pas retenu au départ : démarrer Android seul est précisément l’occasion d’exploiter le moteur texte Android sans couche intermédiaire. Ce choix pourra être rouvert une fois la proposition typographique validée.")

    add_heading(doc, "5. Architecture préconisée", 1)
    add_callout(doc, "Architecture cible", "Une application Compose modulaire et offline-first ; un domaine éditorial indépendant de l’UI ; Room pour le corpus, les positions et l’index FTS4 ; DataStore pour les préférences ; une interface ReaderEngine permettant de remplacer la surface Compose par StaticLayout sans réécrire la navigation ou la recherche.")
    add_heading(doc, "5.1 Modules", 2)
    add_table(doc,
              ["Module", "Responsabilité", "Règle d’architecture"],
              [
                  [":app", "Assemblage, navigation racine, injection, thèmes.", "Aucune logique éditoriale."],
                  [":core:model", "EditionId, TextAnchor, Passage, ReadingPosition, SearchQuery.", "Kotlin pur, stable et testable."],
                  [":core:data", "Room, FTS4, import du paquet, repositories.", "Aucune dépendance UI."],
                  [":feature:reader", "Surface de lecture, réglages, sélection, reprise.", "Dépend d’une interface ReaderEngine."],
                  [":feature:search", "Saisie, syntaxe, filtres, résultats, surlignage.", "Retourne toujours un TextAnchor."],
                  [":feature:navigation", "Sommaire, historique, signets, liens profonds.", "Les routes utilisent des identifiants stables."],
                  [":benchmark", "Macrobenchmarks, Baseline Profiles, corpus de stress.", "Exécuté sur appareils physiques de référence."],
                  ["tools/corpus", "Conversion, validation, génération SQLite et rapports.", "Reproductible en CI, jamais exécuté dans l’app."],
              ], [1850, 3850, 3660], header_fill=NAVY)

    add_heading(doc, "5.2 Modèle d’ancrage", 2)
    add_paragraph(doc, "La position de lecture doit survivre à un changement de taille, de marge ou de moteur. Elle sera définie par (editionId, volumeId, blockId, characterOffset) et complétée par une courte empreinte contextuelle avant/après. Au redémarrage, l’application tente l’identifiant exact ; si le corpus a changé, elle retrouve le contexte et enregistre la migration. Les pixels et numéros de page ne sont que des projections temporaires.")
    add_heading(doc, "5.3 Flux principal", 2)
    list_num_id = restart_numbering(doc, number_num_id)
    for step in [
        "Le repository charge les métadonnées et une fenêtre de blocs autour de l’ancrage courant.",
        "La surface ReaderEngine compose ces blocs avec le profil typographique actif et expose les offsets visibles.",
        "La position est enregistrée de façon temporisée, puis immédiatement lors d’un changement de volume ou de la mise en arrière-plan.",
        "Une recherche renvoie des résultats porteurs de TextAnchor ; l’ouverture pousse l’emplacement précédent dans l’historique.",
        "Le retour restaure l’ancrage, pas une coordonnée de défilement fragile."
    ]:
        add_number(doc, step, list_num_id)

    add_heading(doc, "6. Système typographique et rendu", 1)
    add_heading(doc, "6.1 Ce que signifie réellement un contour “doux”", 2)
    add_paragraph(doc, "Un glyphe à l’écran n’a pas besoin d’un filtre de flou. L’anticrénelage calcule déjà une couverture partielle des pixels au bord de la forme, ce qui produit le léger dégradé attendu. Android expose aussi le positionnement sous-pixel, qui évite de contraindre toutes les avances à des coordonnées entières. Le bon objectif n’est donc pas de rendre la lettre floue, mais d’éviter les contours crénelés, les formes trop fines et les contrastes de pixels trop violents.")
    add_paragraph(doc, "Le drapeau LINEAR_TEXT_FLAG ne doit pas être activé par défaut : la documentation Android le destine surtout aux mises à l’échelle animées et précise qu’il désactive le hinting et le cache de glyphes. Pour du texte statique, on conserve l’anticrénelage, le positionnement sous-pixel et les réglages standard du moteur, puis on évalue toute dérogation sur appareil réel.")
    add_heading(doc, "6.2 Fonte recommandée", 2)
    add_paragraph(doc, "Literata est la candidate principale : elle a été conçue pour la lecture longue sur écran, fut créée pour Google Play Books, possède des variantes romaine et italique, un axe de graisse et un axe de taille optique (opsz), et est distribuée sous licence SIL Open Font License. Source Serif 4 formera le témoin : plus classique, très complète, également disponible en tailles optiques et sous licence libre.")
    add_callout(doc, "Hypothèse à tester", "À taille de lecture identique, Literata avec une taille optique calibrée et une graisse légèrement supérieure au Regular standard devrait donner un gris typographique plus calme sur OLED. Cette hypothèse doit être confirmée en aveugle ; elle ne doit pas devenir un choix de marque avant les tests.", fill=PALE_GOLD, accent=GOLD)
    add_heading(doc, "6.3 Profil initial de lecture", 2)
    add_table(doc,
              ["Paramètre", "Valeur de départ", "Raison / test"],
              [
                  ["Corps", "18 sp", "Confort mobile ; plage utilisateur env. 14–28 sp, en respectant l’échelle système."],
                  ["Interligne", "1,45 à 1,52", "Préserver les longues phrases et les diacritiques ; vérifier la densité sur petit écran."],
                  ["Graisse", "400 puis essai 420–450", "Réduire l’impression de traits trop maigres sans empâter les contreformes."],
                  ["Taille optique", "Calibrée autour du corps effectif", "Exploiter opsz ; ne pas supposer une équivalence parfaite sp/point."],
                  ["Alignement", "Aligné à gauche par défaut", "Évite les rivières sur téléphone ; proposer justification avec césure après validation."],
                  ["Césure", "Auto, locale fr-FR", "Réduit les blancs ; inspecter les césures littéraires et les mots propres."],
                  ["Marges", "20–28 dp adaptatives", "Limiter la longueur de ligne ; plus généreuses sur tablette."],
                  ["Couleurs", "Ivoire + encre charbon", "Adoucir sans réduire le contraste ; thèmes clair, sépia et sombre certifiés."],
                  ["Paragraphes", "Retrait de première ligne modéré", "Respecter le rythme littéraire ; aucun retrait après titre ou rupture."],
              ], [1800, 2500, 5060], header_fill=NAVY)

    add_heading(doc, "6.4 Laboratoire typographique", 2)
    add_paragraph(doc, "Le laboratoire doit précéder la construction complète. Il produit trois surfaces interchangeables : Compose Text, Android TextView/StaticLayout, et un témoin WebView. Chacune affiche exactement les mêmes fragments, polices et réglages. Le choix se fait sur des captures à échelle native et sur des appareils physiques, pas seulement dans l’émulateur.")
    for item in [
        "Corpus d’essai : phrases très longues, italiques, guillemets français, apostrophes, tirets, noms propres, accents, espaces insécables, mots rares et un paragraphe d’au moins 5 000 caractères.",
        "Parc minimal : un téléphone OLED haute densité, un milieu de gamme Samsung, un appareil de densité plus faible et une tablette ; modes clair/sombre ; échelle de texte 100 %, 130 % et 200 %.",
        "Inspection : stabilité des formes, crénelage, gris typographique, régularité des blancs, rivières, césures, glyphes de remplacement, sélection et surlignage.",
        "Performance : temps de première composition, p95 du temps de trame pendant le défilement, mémoire, coût d’un changement de taille et restauration d’un ancrage.",
        "Test utilisateur en aveugle : confort après 10 et 30 minutes, préférence, fatigue, capacité à retrouver la ligne et impression de netteté — sans annoncer la technologie."
    ]:
        add_bullet(doc, item, bullet_num_id)

    add_heading(doc, "6.5 Critère de bascule vers StaticLayout", 2)
    add_paragraph(doc, "La surface spécialisée n’est adoptée que si Compose échoue sur au moins un critère important et reproductible : différence typographique préférée par une majorité claire, impossibilité de régler la composition requise, défilement significativement moins fluide, mémoire excessive, ou défaut de sélection/surlignage sans solution raisonnable. Sinon, Compose reste le choix le plus simple, accessible et maintenable.")

    add_heading(doc, "7. Navigation et expérience de lecture", 1)
    add_heading(doc, "7.1 Trois échelles de navigation", 2)
    add_table(doc,
              ["Échelle", "Fonctions", "Détail décisif"],
              [
                  ["Œuvre", "Volumes, parties, chapitres, progression globale.", "Affichage hiérarchique et accès direct, sans jargon bibliographique inutile."],
                  ["Session", "Reprise, précédent/suivant, historique, signets.", "Le bouton Retour ramène au passage précédent après une recherche."],
                  ["Passage", "Barre de progression locale, repères, sélection, lien profond.", "Ancrage textuel stable ; aperçu avant de quitter la position actuelle."],
              ], [1500, 3900, 3960], header_fill=NAVY)
    add_heading(doc, "7.2 Gestes et commandes", 2)
    for item in [
        "Tap au centre : afficher/masquer les commandes ; aucun geste caché n’est indispensable.",
        "Glissement vertical : lecture continue ; zones latérales non actives pour éviter les changements accidentels.",
        "Appui long : sélection native, copier, rechercher dans l’œuvre, ajouter un signet ou partager une référence.",
        "Pincement : ajuster la taille de texte avec reflow, complété par des boutons +/− accessibles et un bouton Réinitialiser.",
        "Touche Retour : fermer les commandes, puis revenir à l’ancrage précédent, puis quitter l’écran ; comportement prévisible et testable."
    ]:
        add_bullet(doc, item, bullet_num_id)
    add_heading(doc, "7.3 Progression", 2)
    add_paragraph(doc, "Éviter les numéros de page artificiels comme identifiant principal. Afficher plutôt le pourcentage du volume, le pourcentage de l’œuvre et le temps de lecture restant comme estimations. Si un mode paginé est ajouté, les pages sont recalculées pour chaque profil typographique et restent une présentation, jamais une clé de données.")

    add_heading(doc, "8. Recherche", 1)
    add_heading(doc, "8.1 Comportement attendu", 2)
    add_paragraph(doc, "La recherche doit être instantanée, explicable et tolérante à la saisie française. Une requête simple ignore la casse et, selon le mode, les diacritiques ; l’expression exacte conserve l’ordre des mots ; les apostrophes droites et courbes sont équivalentes. Les résultats montrent le volume, le chapitre, un extrait centré sur l’occurrence, le nombre d’occurrences et un surlignage fidèle au texte original.")
    add_heading(doc, "8.2 Choix du moteur", 2)
    add_paragraph(doc, "Room sait déclarer des tables FTS4 et permet de garder l’index, le corpus, les signets et les migrations dans un même modèle de données. Pour une seule œuvre — même volumineuse — cette solution est suffisante, déterministe et facile à embarquer. AppSearch est un excellent moteur de recherche local à hautes performances, mais introduit un second stockage et une autre stratégie de sauvegarde ; il sera benchmarké seulement si la collection s’étend ou si les besoins de classement et de recherche multi-types se complexifient.")
    add_heading(doc, "8.3 Index recommandé", 2)
    for item in [
        "Une ligne FTS par bloc éditorial, avec rowid lié à Passage ; colonnes titre de volume, chapitre, texte normalisé et éventuellement noms/lieux enrichis.",
        "Le texte d’affichage reste intact dans la table principale. L’index contient une représentation NFC et une représentation pliée pour la casse, les apostrophes et, si choisi, les diacritiques.",
        "Les extraits sont reconstruits depuis le texte original à partir de l’ancrage, afin que la normalisation ne produise jamais une citation altérée.",
        "Les requêtes dangereuses ou invalides sont échappées ; la syntaxe avancée est exposée par des options claires plutôt que par un langage implicite.",
        "La recherche floue et la lemmatisation française sont reportées : elles nécessitent des évaluations de pertinence et peuvent produire des résultats surprenants dans un texte littéraire."
    ]:
        add_bullet(doc, item, bullet_num_id)
    add_heading(doc, "8.4 Jeu d’évaluation", 2)
    add_paragraph(doc, "Constituer avant le développement un jeu de 100 à 200 requêtes : mots fréquents, mots rares, noms propres, accents, apostrophes, expressions exactes, variantes typographiques, absence de résultat et requêtes longues. Chaque requête possède des résultats attendus et des ancrages de référence. Ce jeu devient un test de non-régression exécuté à chaque nouvelle version du corpus ou du moteur.")

    add_heading(doc, "9. Qualité, accessibilité et performance", 1)
    add_heading(doc, "9.1 Portes de qualité", 2)
    add_table(doc,
              ["Porte", "Critère de sortie", "Preuve"],
              [
                  ["Corpus", "Aucun caractère illisible ; ancrages uniques ; écarts documentés.", "Rapport automatique + échantillon confronté au fac-similé."],
                  ["Typographie", "Aucun glyphe de remplacement, clipping ou césure manifestement fautive sur le corpus d’essai.", "Captures natives + revue sur 4 appareils."],
                  ["Recherche", "Résultats attendus exacts ; p95 < 150 ms à chaud sur appareil de référence.", "Suite de requêtes et benchmark instrumenté."],
                  ["Défilement", "Temps de trame p95 sous le budget de rafraîchissement pendant la lecture.", "Macrobenchmark sur build release."],
                  ["Reprise", "Retour au bon paragraphe et au bon contexte après tout réglage ou redémarrage.", "Tests d’ancrage et migrations de corpus."],
                  ["Accessibilité", "Lecture TalkBack cohérente, 200 % sans chevauchement, contrastes AA.", "Audit manuel + tests Compose/accessibility scanner."],
                  ["Stabilité", "Aucun crash bloquant ; reprise après interruption ; données utilisateur migrées.", "Tests de cycle de vie et pré-lancement Play."],
              ], [1500, 4850, 3010], header_fill=NAVY)
    add_heading(doc, "9.2 Performance dès l’architecture", 2)
    add_paragraph(doc, "Les blocs visibles sont virtualisés, les mises en page coûteuses sont pré-calculées ou mises en cache par profil typographique, et les requêtes s’exécutent hors du thread principal. Les parcours critiques — lancement, ouverture du dernier passage, défilement, recherche, ouverture d’un résultat — alimentent un Baseline Profile généré et benchmarké sur build release. Les optimisations ne sont acceptées qu’avec une mesure avant/après.")

    add_heading(doc, "10. Pilotage du chantier et orchestration multi-agents", 1)
    add_callout(doc, "Mode de pilotage", "Je conserve le rôle d’architecte et d’intégrateur : découpage du backlog, contrats de tâche, choix du modèle, contrôle des dépendances, arbitrages, revues, consolidation et communication. Les agents exécutent des lots bornés ; ils ne redéfinissent pas seuls l’architecture ni le périmètre produit.")
    add_heading(doc, "10.1 Répartition par niveau de modèle", 2)
    add_table(doc,
              ["Niveau", "Travaux confiés", "Travaux exclus / escalade"],
              [
                  ["Sol — pilotage", "Architecture, stratégie éditoriale, protocole typographique, arbitrages, bugs ambigus, revues transverses, validation de release.", "Ne délègue pas la décision finale ; reprend tout lot qui touche plusieurs invariants."],
                  ["Terra — réalisation", "Features bien spécifiées, Room/FTS, UI Compose, tests d’intégration, accessibilité, benchmarks, refactorings bornés, documentation technique.", "Escalade si le contrat se révèle contradictoire, si l’API publique doit changer ou si deux modules sont en conflit."],
                  ["Luna — cadence", "Conversion répétitive du corpus, génération de fixtures, contrôles d’ancrages, lint, exécution de matrices de tests, classification de logs, rapports de captures et tâches mécaniques.", "Ne décide pas d’une correction éditoriale, d’un compromis UX ou d’une architecture ; signale les cas ambigus."],
              ], [1750, 4800, 2810], header_fill=NAVY)
    add_paragraph(doc, "Cette allocation suit le positionnement officiel actuel de la famille GPT‑5.6 : Sol pour la capacité phare, Terra pour l’équilibre intelligence/coût, Luna pour les volumes importants et sensibles au coût. Les noms et disponibilités seront centralisés dans une configuration de projet et réévalués périodiquement ; la stratégie reste fondée sur des classes de tâches, pas sur des tarifs figés.")

    add_heading(doc, "10.2 Contrat de délégation", 2)
    add_paragraph(doc, "Chaque lot confié à un agent comporte exactement les éléments suivants :")
    for item in [
        "objectif observable et valeur produit ;",
        "fichiers ou modules autorisés, interfaces à ne pas modifier et dépendances disponibles ;",
        "critères d’acceptation, commandes de test, appareil ou fixture de référence ;",
        "preuves attendues : diff, résultats de tests, benchmark, captures ou rapport de validation ;",
        "conditions d’arrêt et d’escalade ; nombre maximal de tentatives ;",
        "format de compte rendu : décision, changements, vérifications, risques résiduels."
    ]:
        add_bullet(doc, item, bullet_num_id)
    add_heading(doc, "10.3 Parallélisme maîtrisé", 2)
    add_paragraph(doc, "Les tâches indépendantes sont parallélisées — par exemple corpus, prototype Compose et jeu de recherche — mais deux agents ne modifient pas simultanément le même module. Chaque lot travaille sur une branche ou un worktree dédié. Je maintiens la carte des dépendances, séquence les changements d’interface et intègre par petits incréments. Les lots qui dépendent d’une décision typographique restent bloqués jusqu’à la porte correspondante, afin de ne pas industrialiser une hypothèse.")
    add_heading(doc, "10.4 Boucle de contrôle", 2)
    list_num_id = restart_numbering(doc, number_num_id)
    for step in [
        "Cadrer : formuler le résultat, les invariants et la preuve attendue.",
        "Router : confier au modèle le moins coûteux capable de réussir de façon fiable.",
        "Exécuter : laisser l’agent travailler dans un périmètre isolé, avec arrêts explicites.",
        "Vérifier : tests automatiques, revue de diff, inspection visuelle et benchmark selon le lot.",
        "Escalader : passer de Luna à Terra, puis de Terra à Sol si le défaut persiste ou requiert un jugement.",
        "Intégrer : fusionner uniquement un lot vert, mettre à jour la décision d’architecture et communiquer le nouvel état."
    ]:
        add_number(doc, step, list_num_id)
    add_heading(doc, "10.5 Garde-fous", 2)
    for item in [
        "Un agent ne change jamais le corpus canonique sans produire un diff éditorial lisible et une provenance.",
        "Une capture ou un score ne remplace pas une vérification sur appareil physique pour la typographie.",
        "Aucune mutation externe — publication Play Store, achat, compte, message — sans validation explicite.",
        "Les tests générés par le même agent que le code sont revus ; les tests d’acceptation critiques sont définis avant l’implémentation.",
        "Toute optimisation conserve une version de référence et une mesure reproductible.",
        "Les sorties d’agents sont des propositions ; la responsabilité de l’intégration et de la qualité reste centralisée."
    ]:
        add_bullet(doc, item, bullet_num_id)

    add_heading(doc, "11. Feuille de route", 1)
    add_table(doc,
              ["Phase", "Durée indicative", "Livrables et porte de sortie"],
              [
                  ["0 — Cadrage éditorial", "1–2 semaines", "Edition choisie, audit de droits, manifeste des sources, corpus d’essai, décisions produit MVP."],
                  ["1 — Laboratoire typographique", "2–3 semaines", "3 prototypes comparables, protocole, captures, benchmarks, tests utilisateurs ; choix documenté du ReaderEngine."],
                  ["2 — Socle technique", "2 semaines", "Modules Gradle, modèle d’ancrage, paquet corpus v0, Room/FTS4, navigation racine, CI et tests de base."],
                  ["3 — Lecture alpha", "3–4 semaines", "Lecteur complet, thèmes, réglages, reprise, sommaire, signets, accessibilité initiale."],
                  ["4 — Recherche et navigation avancée", "2–3 semaines", "FTS, extraits, filtres, historique, liens profonds, jeu de pertinence vert."],
                  ["5 — Durcissement bêta", "3 semaines", "Appareils physiques, Macrobenchmarks, Baseline Profile, migrations, audit corpus, pré-lancement Play."],
                  ["6 — Publication contrôlée", "1–2 semaines", "Bêta fermée, télémétrie minimale consentie, corrections, fiche Store et plan de retour arrière."],
              ], [1800, 1600, 5960], header_fill=NAVY)
    add_paragraph(doc, "Estimation globale : environ 14 à 19 semaines pour une première version publiable à petite équipe assistée par agents, sous réserve d’une décision rapide sur l’édition et d’un laboratoire typographique concluant. Le mode multi-agents réduit surtout le temps calendaire des lots indépendants ; il ne doit pas réduire le temps consacré aux décisions éditoriales et aux essais physiques.")

    add_heading(doc, "12. Backlog initial par lots", 1)
    add_table(doc,
              ["Lot", "Responsable principal", "Définition de fini"],
              [
                  ["A. Corpus et provenance", "Terra + Luna ; revue Sol", "Pipeline reproductible, manifeste, contrôles, SQLite signé, échantillon validé."],
                  ["B. Spike Compose", "Terra", "Surface virtualisée, Literata/Source Serif, césure, sélection, captures et mesures."],
                  ["C. Spike StaticLayout", "Terra", "Même corpus et réglages ; parité sélection/accessibilité ; benchmark comparable."],
                  ["D. Banc typographique", "Luna pour exécution ; Sol pour protocole", "Matrice appareils/profils, captures nommées, rapport sans jugement automatique final."],
                  ["E. Recherche FTS", "Terra", "Syntaxe, normalisation, résultats ancrés, 100–200 requêtes vertes, p95 cible."],
                  ["F. Navigation", "Terra", "Sommaire, historique, signets, deep links, migrations d’ancrage testées."],
                  ["G. Accessibilité", "Terra + revue Sol", "TalkBack, 200 %, contraste, commandes alternatives aux gestes, audit sans défaut bloquant."],
                  ["H. Performance/release", "Terra ; Luna pour matrices", "Baseline Profile, macrobenchmarks, build signé de test, rapport de régression."],
              ], [2000, 2300, 5060], header_fill=NAVY)

    add_heading(doc, "13. Risques et réponses", 1)
    add_table(doc,
              ["Risque", "Impact", "Réponse"],
              [
                  ["Edition ou droits mal définis", "Blocage de publication ou refonte du corpus.", "Décision en phase 0, avis juridique ciblé, manifeste de provenance."],
                  ["Sur‑ingénierie du rendu", "Retard, dette d’accessibilité.", "Spike limité, critères de bascule préalables, Compose par défaut."],
                  ["Variabilité entre appareils", "Qualité inégale ou défauts OEM.", "Fonte embarquée, parc physique, captures natives, profils adaptatifs limités."],
                  ["Ancrages fragiles", "Signets et résultats déplacés.", "Identifiants + offsets + empreinte contextuelle, tests de migration."],
                  ["Recherche “intelligente” trop tôt", "Résultats imprévisibles.", "Exactitude FTS d’abord ; pertinence floue évaluée sur un corpus annoté."],
                  ["Agents produisant des changements divergents", "Conflits et régressions.", "Lots isolés, propriétaire de module, contrats, intégration centralisée."],
                  ["Tests esthétiques subjectifs", "Arbitrages sans fin.", "Protocole aveugle, critères quantitatifs et décision documentée."],
                  ["Application trop volumineuse", "Téléchargement et installation pénalisés.", "Mesurer fonte + corpus + index ; paquet de contenu téléchargeable si nécessaire."],
              ], [2600, 2900, 3860], header_fill=RISK)

    add_heading(doc, "14. Décisions à prendre avec le commanditaire", 1)
    list_num_id = restart_numbering(doc, number_num_id)
    for item in [
        "Quelle édition historique doit faire autorité, et accepte-t-on de montrer explicitement sa date et ses particularités ?",
        "Le texte intégral doit-il être inclus dans l’APK initial ou téléchargé lors du premier lancement ?",
        "La première expérience doit-elle être strictement continue, ou un mode paginé est-il indispensable dès le MVP ?",
        "Souhaite-t-on un compte et une synchronisation dès la première version, ou privilégie-t-on une application locale et privée ?",
        "Quel degré de personnalisation typographique : profil soigneusement curaté ou nombreux réglages avancés ?",
        "Quels appareils réels représentent le public prioritaire et seront disponibles pour le laboratoire ?"
    ]:
        add_number(doc, item, list_num_id)
    add_callout(doc, "Prochaine étape proposée", "Lancer la phase 0 et le laboratoire typographique en parallèle : un lot constitue le corpus d’essai et la provenance ; deux lots réalisent les surfaces Compose et StaticLayout ; un quatrième prépare le banc de comparaison. À l’issue, je consolide les preuves, tranche l’architecture de lecture et transforme ce document en backlog exécutable.", fill=PALE_BLUE, accent=GREEN)

    add_heading(doc, "15. Sources et références", 1)
    add_paragraph(doc, "Consultées le 30 août 2026. Les capacités, versions et disponibilités techniques doivent être revérifiées au démarrage du développement.", italic=True)
    sources = [
        ("Android Developers — StaticLayout et stratégie de composition", "https://developer.android.com/reference/android/text/StaticLayout.html"),
        ("Android Developers — StaticLayout.Builder : césure et qualité de coupure", "https://developer.android.com/reference/android/text/StaticLayout.Builder"),
        ("Android Developers — Paint : anticrénelage, sous-pixel et LINEAR_TEXT_FLAG", "https://developer.android.com/reference/android/graphics/Paint"),
        ("Android Developers — Fontes variables dans Jetpack Compose", "https://developer.android.com/develop/ui/compose/text/fonts"),
        ("Android Developers — Style de paragraphe, LineBreak et Hyphens", "https://developer.android.com/develop/ui/compose/text/style-paragraph"),
        ("Android Developers — Contenu redimensionnable et accessibilité", "https://developer.android.com/develop/ui/compose/accessibility/scalable-content"),
        ("Android Developers — Room FTS4", "https://developer.android.com/reference/androidx/room/Fts4"),
        ("Android Developers — AppSearch", "https://developer.android.com/develop/ui/views/search/appsearch"),
        ("Android Developers — Baseline Profiles", "https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile"),
        ("Google Fonts — Literata, famille variable pour la lecture longue", "https://github.com/googlefonts/literata"),
        ("Adobe Fonts — Source Serif", "https://github.com/adobe-fonts/source-serif"),
        ("Gallica / BnF — À la recherche du temps perdu : manuscrits et éditions publiées", "https://gallica.bnf.fr/selections/fr/html/litteratures/la-recherche-du-temps-perdu"),
        ("BnF API et jeux de données — auteurs du domaine public", "https://api.bnf.fr/fr/node/2807"),
        ("OpenAI Developers — Guide de la famille GPT‑5.6 et multi‑agent", "https://developers.openai.com/api/docs/guides/latest-model"),
    ]
    sources_num_id = restart_numbering(doc, number_num_id)
    for i, (label, url) in enumerate(sources, 1):
        p = doc.add_paragraph(style="Normal")
        attach_numbering(p, sources_num_id)
        p.paragraph_format.left_indent = Inches(0.375)
        p.paragraph_format.first_line_indent = Inches(-0.194)
        p.paragraph_format.space_after = Pt(5)
        p.paragraph_format.line_spacing = 1.15
        add_hyperlink(p, label, url)

    # Update fields on open.
    settings = doc.settings._element
    update_fields = settings.find(qn("w:updateFields"))
    if update_fields is None:
        update_fields = OxmlElement("w:updateFields")
        settings.append(update_fields)
    update_fields.set(qn("w:val"), "true")

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    build()

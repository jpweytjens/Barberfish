"""
Generate one chart per zone palette of its colors at five to nine zones.

Each row is a zone count and each column a color, so a color keeps its column
as zones are added and the zone numbers shift around it. A palette with fewer
colors than zones repeats its top color in extra columns that carry no color
code. HSLuv has no fixed colors, so each of its rows spreads over the full
width instead.

The colors and the selection tables are read from `ZoneColoring.kt`.

Outputs land in `docs/palettes/palette-zones-<slug>.svg`, and the phone versions,
narrower and without the color codes, in `palette-zones-<slug>_phone.svg`. The
power and HR charts that share a row are narrow on every screen.

Usage
-----
uv run scripts/generate_zone_count_charts.py
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from pathlib import Path

from figure_style import outlined_text, setup
from palettes import PALETTES_BY_KOTLIN_NAME, ZONE_COLORING_KT, best_text_on_background

# (slug, colors, selection table)
CHARTS: list[tuple[str, str, str]] = [
    ("karoo", "karooZoneColors", "karooZoneSelection"),
    ("barberfish", "barberfishZoneColors", "barberfishZoneSelection"),
    ("wahoo", "wahooZoneColors", "wahooZoneSelection"),
    ("wahoo-legacy-power", "wahooLegacyPowerColors", "wahooLegacyPowerSelection"),
    ("wahoo-legacy-hr", "wahooLegacyPowerColors", "wahooLegacyHrSelection"),
    ("zwift-power", "zwiftPowerColors", "zwiftPowerSelection"),
    ("zwift-hr", "zwiftPowerColors", "zwiftHrSelection"),
    ("intervals", "intervalsPowerColors", "intervalsZoneSelection"),
    ("hsluv", "hsluvZoneColors", "hsluvZoneSelection"),
]
STRETCHED = {"hsluv"}
# Shown side by side, where the wide layout would shrink past reading.
PAIRED = {"wahoo-legacy-power", "wahoo-legacy-hr", "zwift-power", "zwift-hr"}
ZONE_COUNTS = range(5, 10)

CELL_H = 34
ROW_GAP = 3
HEADER_H = 18


@dataclass(frozen=True)
class Layout:
    """A chart's widths in px, and whether it has room for the color codes."""

    cell_w: float
    gap: float
    label_w: float
    codes: bool


WIDE = Layout(cell_w=78, gap=3, label_w=64, codes=True)
# Nine columns in 360 px.
NARROW = Layout(cell_w=32, gap=2, label_w=54, codes=False)

# Mid grey reads on both the light and the dark GitHub theme.
LABEL_COLOR = "#888888"

_SELECTION_RE = re.compile(
    r"internal val (\w+Selection) =\n    listOf\(\n((?:        listOf\([\d, ]+\),\n)+)"
)
_ROW_RE = re.compile(r"listOf\(([\d, ]+)\),")


def parse_zone_selections(path: Path = ZONE_COLORING_KT) -> dict[str, list[list[int]]]:
    """Parse every `*Selection` table: row n lists the color indices for n zones."""
    return {
        name: [[int(i) for i in row.split(",")] for row in _ROW_RE.findall(body)]
        for name, body in _SELECTION_RE.findall(path.read_text(encoding="utf-8"))
    }


def _cell(x: float, y: int, width: float, color: str, zone: int, code: str = "") -> str:
    ink = best_text_on_background(color)
    middle = x + width / 2
    label = outlined_text(
        f"Z{zone}", middle, y + (15 if code else 22), size=13, color=ink, weight=600
    )
    if code:
        label += outlined_text(code, middle, y + 28, size=9, color=ink)
    return (
        f'<rect x="{x:.1f}" y="{y}" width="{width:.1f}" height="{CELL_H}" rx="3" '
        f'fill="{color}" />{label}'
    )


def _row_label(y: int, count: int) -> str:
    return outlined_text(
        f"{count} zones", 0, y + 22, size=12, color=LABEL_COLOR, centered=False
    )


def _svg(width: float, height: int, parts: list[str]) -> str:
    body = "\n".join(parts)
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width:.0f}" height="{height}" '
        f'viewBox="0 0 {width:.0f} {height}">\n{body}\n</svg>\n'
    )


def render_by_color(colors: list[str], table: list[list[int]], layout: Layout) -> str:
    """Render the chart with one column per color and extra columns for repeats."""
    rows = {count: table[count - 1] for count in ZONE_COUNTS}
    used = sorted({i for row in rows.values() for i in row})
    repeats = max(len(row) - len(set(row)) for row in rows.values())
    step = layout.cell_w + layout.gap
    parts = [
        outlined_text(
            colors[i],
            layout.label_w + column * step + layout.cell_w / 2,
            12,
            size=10,
            color=LABEL_COLOR,
        )
        for column, i in enumerate(used)
        if layout.codes
    ]
    y = HEADER_H if layout.codes else 0
    for count, row in rows.items():
        parts.append(_row_label(y, count))
        seen: set[int] = set()
        for zone, i in enumerate(row, start=1):
            column = (
                used.index(i) if i not in seen else len(used) + zone - 1 - len(seen)
            )
            seen.add(i)
            parts.append(
                _cell(layout.label_w + column * step, y, layout.cell_w, colors[i], zone)
            )
        y += CELL_H + ROW_GAP
    return _svg(layout.label_w + (len(used) + repeats) * step, y, parts)


def render_stretched(colors: list[str], table: list[list[int]], layout: Layout) -> str:
    """Render the chart with every row spread over the full width."""
    width = layout.label_w + max(ZONE_COUNTS) * (layout.cell_w + layout.gap)
    parts: list[str] = []
    y = 0
    for count in ZONE_COUNTS:
        parts.append(_row_label(y, count))
        cell_w = (width - layout.label_w - count * layout.gap) / count
        for zone, i in enumerate(table[count - 1], start=1):
            x = layout.label_w + (zone - 1) * (cell_w + layout.gap)
            parts.append(
                _cell(
                    x,
                    y,
                    cell_w,
                    colors[i],
                    zone,
                    code=colors[i] if layout.codes else "",
                )
            )
        y += CELL_H + ROW_GAP
    return _svg(width, y, parts)


def main() -> None:
    setup()
    out_dir = Path(__file__).parent.parent / "docs" / "palettes"
    out_dir.mkdir(parents=True, exist_ok=True)
    selections = parse_zone_selections()
    for slug, colors_name, table_name in CHARTS:
        render = render_stretched if slug in STRETCHED else render_by_color
        colors, table = PALETTES_BY_KOTLIN_NAME[colors_name], selections[table_name]
        layouts = {"": NARROW} if slug in PAIRED else {"": WIDE, "_phone": NARROW}
        for suffix, layout in layouts.items():
            path = out_dir / f"palette-zones-{slug}{suffix}.svg"
            path.write_text(render(colors, table, layout), encoding="utf-8")
            print(f"wrote {path}")


if __name__ == "__main__":
    main()

"""
Generate one chart per zone palette of its colors at five to nine zones.

Each row is a zone count and each column a color, so a color keeps its column
as zones are added and the zone numbers shift around it. A palette with fewer
colors than zones repeats its top color in extra columns that carry no color
code. HSLuv has no fixed colors, so each of its rows spreads over the full
width instead.

The colors and the selection tables are read from `ZoneColoring.kt`.

Outputs land in `docs/palettes/palette-zones-<slug>.svg`.

Usage
-----
uv run scripts/generate_zone_count_charts.py
"""

from __future__ import annotations

import re
from pathlib import Path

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
ZONE_COUNTS = range(5, 10)

CELL_W = 78
CELL_H = 34
GAP = 3
LABEL_W = 64
HEADER_H = 18
# Mid grey reads on both the light and the dark GitHub theme.
LABEL_COLOR = "#888888"
FONT = 'font-family="-apple-system, system-ui, sans-serif"'
MONO = 'font-family="ui-monospace, Menlo, monospace"'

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
    label = (
        f'<text x="{middle:.1f}" y="{y + (15 if code else 22)}" fill="{ink}" '
        f'font-size="13" font-weight="600" text-anchor="middle" {FONT}>Z{zone}</text>'
    )
    if code:
        label += (
            f'<text x="{middle:.1f}" y="{y + 28}" fill="{ink}" font-size="9" '
            f'text-anchor="middle" {MONO}>{code}</text>'
        )
    return (
        f'<rect x="{x:.1f}" y="{y}" width="{width:.1f}" height="{CELL_H}" rx="3" '
        f'fill="{color}" />{label}'
    )


def _row_label(y: int, count: int) -> str:
    return (
        f'<text x="0" y="{y + 22}" fill="{LABEL_COLOR}" font-size="12" {FONT}>'
        f"{count} zones</text>"
    )


def _svg(width: float, height: int, parts: list[str]) -> str:
    body = "\n".join(parts)
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width:.0f}" height="{height}" '
        f'viewBox="0 0 {width:.0f} {height}">\n{body}\n</svg>\n'
    )


def render_by_color(colors: list[str], table: list[list[int]]) -> str:
    """Render the chart with one column per color and extra columns for repeats."""
    rows = {count: table[count - 1] for count in ZONE_COUNTS}
    used = sorted({i for row in rows.values() for i in row})
    repeats = max(len(row) - len(set(row)) for row in rows.values())
    step = CELL_W + GAP
    parts = [
        f'<text x="{LABEL_W + column * step + CELL_W / 2}" y="12" fill="{LABEL_COLOR}" '
        f'font-size="10" text-anchor="middle" {MONO}>{colors[i]}</text>'
        for column, i in enumerate(used)
    ]
    y = HEADER_H
    for count, row in rows.items():
        parts.append(_row_label(y, count))
        seen: set[int] = set()
        for zone, i in enumerate(row, start=1):
            column = (
                used.index(i) if i not in seen else len(used) + zone - 1 - len(seen)
            )
            seen.add(i)
            parts.append(_cell(LABEL_W + column * step, y, CELL_W, colors[i], zone))
        y += CELL_H + GAP
    return _svg(LABEL_W + (len(used) + repeats) * step, y, parts)


def render_stretched(colors: list[str], table: list[list[int]]) -> str:
    """Render the chart with every row spread over the full width."""
    width = LABEL_W + max(ZONE_COUNTS) * (CELL_W + GAP)
    parts: list[str] = []
    y = 0
    for count in ZONE_COUNTS:
        parts.append(_row_label(y, count))
        cell_w = (width - LABEL_W - count * GAP) / count
        for zone, i in enumerate(table[count - 1], start=1):
            x = LABEL_W + (zone - 1) * (cell_w + GAP)
            parts.append(_cell(x, y, cell_w, colors[i], zone, code=colors[i]))
        y += CELL_H + GAP
    return _svg(width, y, parts)


def main() -> None:
    out_dir = Path(__file__).parent.parent / "docs" / "palettes"
    out_dir.mkdir(parents=True, exist_ok=True)
    selections = parse_zone_selections()
    for slug, colors_name, table_name in CHARTS:
        render = render_stretched if slug in STRETCHED else render_by_color
        path = out_dir / f"palette-zones-{slug}.svg"
        path.write_text(
            render(PALETTES_BY_KOTLIN_NAME[colors_name], selections[table_name]),
            encoding="utf-8",
        )
        print(f"wrote {path}")


if __name__ == "__main__":
    main()

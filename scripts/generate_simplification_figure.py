"""
Generate the figure that shows how the elevation profile is simplified.

A short made-up trace, a flat run into a climb, is drawn twice. The top panel
shows every point with the triangle it forms with its two neighbours, labelled
with its area in m². The bottom panel shows what survives the Medium level of
the Profile's Simplification setting, each stretch filled in the Barberfish
color of its average grade, over the original trace.

The simplification here repeats the one in `ElevationSparkline.kt` (smallest
triangle first, neighbours re-ranked after each removal) for illustration;
the Kotlin code is the authority. The Medium threshold is read from
`Settings.kt`, the colors from `GradeBands.kt`.

Output lands in `docs/figures/simplification.svg`.

Usage
-----
uv run scripts/generate_simplification_figure.py
"""

from __future__ import annotations

import re
from pathlib import Path

from palettes import _ALL_GRADE_BANDS

REPO = Path(__file__).resolve().parent.parent
SETTINGS_KT = (
    REPO / "app/src/main/kotlin/com/jpweytjens/barberfish/extension/Settings.kt"
)
OUTPUT = REPO / "docs/figures/simplification.svg"

DISTANCE_M = list(range(0, 801, 50))
ELEVATION_M = [
    10.0, 10.7, 9.9, 10.6, 9.9, 10.5, 10.2, 13.4, 16.1,
    19.5, 22.2, 22.6, 27.3, 31.5, 36.2, 36.6, 36.0,
]  # fmt: skip

WIDTH = 720
PANEL_H = 200
PAD_X = 24
PAD_TOP = 34
PAD_BOTTOM = 18
ELEVATION_RANGE = (8.0, 38.0)
# Mid grey reads on both the light and the dark theme.
INK = "#888888"
FIRST_TO_GO = "#EA6607"
FONT = 'font-family="-apple-system, system-ui, sans-serif"'


def medium_min_area() -> float:
    """The m² floor of the Profile's Medium simplification level."""
    match = re.search(r'MEDIUM\("Medium", ([\d.]+)f\)', SETTINGS_KT.read_text())
    if match is None:
        raise ValueError("Medium level not found in Settings.kt")
    return float(match.group(1))


def triangle_area(
    a: tuple[float, float], b: tuple[float, float], c: tuple[float, float]
) -> float:
    return 0.5 * abs((b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]))


def simplify(
    points: list[tuple[float, float]], min_area: float
) -> list[tuple[float, float]]:
    """Drop the smallest triangle until every remaining one is at least `min_area`."""
    alive = list(points)
    while len(alive) > 2:
        areas = [triangle_area(*alive[i - 1 : i + 2]) for i in range(1, len(alive) - 1)]
        smallest = min(range(len(areas)), key=areas.__getitem__)
        if areas[smallest] >= min_area:
            break
        del alive[smallest + 1]
    return alive


def grade_color(grade_percent: float) -> str:
    """The Barberfish band color for a grade: the first band whose floor it reaches."""
    return next(
        color
        for floor, color in _ALL_GRADE_BANDS["BARBERFISH_GRADE_BANDS"]
        if grade_percent >= floor
    )


def to_svg(distance: float, elevation: float, top: float) -> tuple[float, float]:
    x = PAD_X + (distance - DISTANCE_M[0]) / (DISTANCE_M[-1] - DISTANCE_M[0]) * (
        WIDTH - 2 * PAD_X
    )
    low, high = ELEVATION_RANGE
    plot_h = PANEL_H - PAD_TOP - PAD_BOTTOM
    y = top + PAD_TOP + (high - elevation) / (high - low) * plot_h
    return x, y


def polyline(points: list[tuple[float, float]], top: float) -> str:
    return " ".join(
        f"{x:.1f},{y:.1f}" for x, y in (to_svg(d, e, top) for d, e in points)
    )


def title(text: str, top: float) -> str:
    return f'<text x="{PAD_X}" y="{top + 16}" fill="{INK}" font-size="13" {FONT}>{text}</text>'


def every_point_panel(points: list[tuple[float, float]], top: float) -> list[str]:
    areas = {
        i: triangle_area(*points[i - 1 : i + 2]) for i in range(1, len(points) - 1)
    }
    first = min(areas, key=areas.__getitem__)
    parts = [
        title("Every point, with the triangle it forms with its neighbours (m²)", top)
    ]
    for i, area in areas.items():
        color = FIRST_TO_GO if i == first else INK
        parts.append(
            f'<polygon points="{polyline(points[i - 1 : i + 2], top)}" fill="{color}" '
            f'fill-opacity="{0.6 if i == first else 0.3}"/>'
        )
        x, y = to_svg(*points[i], top)
        parts.append(
            f'<text x="{x:.1f}" y="{y - 8:.1f}" fill="{color}" font-size="11" '
            f'text-anchor="middle" {FONT}>{area:.0f}</text>'
        )
    parts.append(
        f'<polyline points="{polyline(points, top)}" fill="none" stroke="{INK}" stroke-width="2"/>'
    )
    parts += [
        f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3" fill="{INK}"/>'
        for x, y in (to_svg(d, e, top) for d, e in points)
    ]
    return parts


def simplified_panel(
    points: list[tuple[float, float]], min_area: float, top: float
) -> list[str]:
    kept = simplify(points, min_area)
    floor = top + PANEL_H - PAD_BOTTOM
    parts = [title(f"Medium: triangles under {min_area:.0f} m² dropped", top)]
    for (d1, e1), (d2, e2) in zip(kept, kept[1:]):
        grade = round((e2 - e1) / (d2 - d1) * 100) + 0.0
        (x1, y1), (x2, y2) = to_svg(d1, e1, top), to_svg(d2, e2, top)
        parts.append(
            f'<polygon points="{x1:.1f},{floor} {x1:.1f},{y1:.1f} {x2:.1f},{y2:.1f} {x2:.1f},{floor}" '
            f'fill="{grade_color(grade)}"/>'
        )
        parts.append(
            f'<text x="{(x1 + x2) / 2:.1f}" y="{floor - 6}" fill="#000000" font-size="11" '
            f'text-anchor="middle" {FONT}>{grade:.0f}%</text>'
        )
    parts.append(
        f'<polyline points="{polyline(points, top)}" fill="none" stroke="{INK}" '
        f'stroke-width="1.5" stroke-dasharray="3 3"/>'
    )
    return parts


def render() -> str:
    points = list(zip(map(float, DISTANCE_M), ELEVATION_M))
    body = every_point_panel(points, 0) + simplified_panel(
        points, medium_min_area(), PANEL_H
    )
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{2 * PANEL_H}" '
        f'viewBox="0 0 {WIDTH} {2 * PANEL_H}">\n' + "\n".join(body) + "\n</svg>\n"
    )


if __name__ == "__main__":
    OUTPUT.parent.mkdir(exist_ok=True)
    OUTPUT.write_text(render())
    print(OUTPUT)

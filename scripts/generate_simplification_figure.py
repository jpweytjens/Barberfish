"""
Generate the figure that shows how the elevation profile is simplified.

The Paterberg from the Ronde van Vlaanderen fixture, a flat run, the climb and
the start of the descent, is drawn once per Simplification level: Off, Mild
and Max. Each row fills every stretch in the Barberfish color of its average
grade, draws the points that are kept as a grey line with dots, and labels the
triangle each kept point forms with its neighbours with its area in m². In the
simplified rows, every dropped point leaves a light red triangle, drawn as it
was at the moment its area was the smallest left and under the level's floor.

The simplification here repeats the one in `ElevationSparkline.kt` (smallest
triangle first, neighbours measured again after each removal) for
illustration; the Kotlin code is the authority. The fixture and the level
floors are read from the Kotlin sources, the colors from `GradeBands.kt`.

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
KOTLIN = REPO / "app/src/main/kotlin/com/jpweytjens/barberfish"
SETTINGS_KT = KOTLIN / "extension/Settings.kt"
ELEVATION_SPARKLINE_KT = KOTLIN / "datatype/shared/ElevationSparkline.kt"
OUTPUT = REPO / "docs/figures/simplification.svg"

Point = tuple[float, float]

# The Paterberg in the fixture: flat run, foot, climb, summit, start of the descent.
WINDOW_M = (6140.0, 7090.0)
LEVELS = ["Off", "Mild", "Max"]

WIDTH = 720
ROW_H = 190
PAD_X = 24
PAD_TOP = 40
PAD_BOTTOM = 8
ELEVATION_RANGE = (28.0, 78.0)
MIN_LABEL_WIDTH = 30
# Mid grey reads on both the light and the dark theme.
INK = "#888888"
DROPPED = "#F28B82"
FONT = 'font-family="-apple-system, system-ui, sans-serif"'


def fixture() -> list[Point]:
    """The Paterberg stretch of `rvvElevationFixture`, as (distance, elevation) in m."""
    source = ELEVATION_SPARKLINE_KT.read_text()
    start = source.index("internal fun rvvElevationFixture")
    body = source[start : source.index(")\n", source.index("listOf(", start))]
    points = [
        (float(d), float(e)) for d, e in re.findall(r"([\d.]+)f to ([\d.]+)f", body)
    ]
    low, high = WINDOW_M
    return [(d, e) for d, e in points if low <= d <= high]


def level_floors() -> dict[str, float]:
    """The m² floor of each Simplification level of the Profile."""
    body = SETTINGS_KT.read_text().split("enum class ElevationSimplification")[1]
    return {
        label: float(area)
        for label, area in re.findall(r'"(\w+)", ([\d.]+)f', body)[:4]
    }


def triangle_area(a: Point, b: Point, c: Point) -> float:
    return 0.5 * abs((b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]))


def simplify(
    points: list[Point], min_area: float
) -> tuple[list[Point], list[tuple[Point, Point, Point]]]:
    """Drop the smallest triangle until every remaining one is at least `min_area`.

    Returns the kept points and, for every dropped point, its triangle at the moment
    it was dropped.
    """
    kept = list(points)
    dropped = []
    while len(kept) > 2:
        areas = [triangle_area(*kept[i - 1 : i + 2]) for i in range(1, len(kept) - 1)]
        smallest = min(range(len(areas)), key=areas.__getitem__)
        if areas[smallest] >= min_area:
            break
        dropped.append((kept[smallest], kept[smallest + 1], kept[smallest + 2]))
        del kept[smallest + 1]
    return kept, dropped


def grade_color(grade_percent: float) -> str:
    """The Barberfish band color for a grade: the first band whose floor it reaches."""
    return next(
        color
        for floor, color in _ALL_GRADE_BANDS["BARBERFISH_GRADE_BANDS"]
        if grade_percent >= floor
    )


class Row:
    """Maps distance and elevation to the pixels of one row of the figure."""

    def __init__(self, points: list[Point], top: float) -> None:
        self.start, self.end = points[0][0], points[-1][0]
        self.top = top
        self.floor = top + ROW_H - PAD_BOTTOM

    def xy(self, point: Point) -> tuple[float, float]:
        distance, elevation = point
        x = PAD_X + (distance - self.start) / (self.end - self.start) * (
            WIDTH - 2 * PAD_X
        )
        low, high = ELEVATION_RANGE
        y = self.floor - (elevation - low) / (high - low) * (
            self.floor - self.top - PAD_TOP
        )
        return x, y

    def path(self, points: list[Point] | tuple[Point, ...]) -> str:
        return " ".join(f"{x:.1f},{y:.1f}" for x, y in map(self.xy, points))


def row(points: list[Point], level: str, min_area: float, top: float) -> list[str]:
    kept, dropped = simplify(points, min_area)
    grid = Row(points, top)
    title = (
        "Off: every point, with the triangle it forms with its neighbours (m²)"
        if level == "Off"
        else f"{level}: triangles under {min_area:.0f} m² dropped"
    )
    parts = [
        f'<text x="{PAD_X}" y="{top + 18}" fill="{INK}" font-size="13" {FONT}>{title}</text>'
    ]

    for a, b in zip(kept, kept[1:]):
        grade = round((b[1] - a[1]) / (b[0] - a[0]) * 100) + 0.0
        (x1, y1), (x2, y2) = grid.xy(a), grid.xy(b)
        parts.append(
            f'<polygon points="{x1:.1f},{grid.floor} {x1:.1f},{y1:.1f} {x2:.1f},{y2:.1f} '
            f'{x2:.1f},{grid.floor}" fill="{grade_color(grade)}"/>'
        )
        if x2 - x1 >= MIN_LABEL_WIDTH:
            parts.append(
                f'<text x="{(x1 + x2) / 2:.1f}" y="{grid.floor - 6}" fill="#000000" '
                f'font-size="11" text-anchor="middle" {FONT}>{grade:.0f}%</text>'
            )

    for i in range(1, len(kept) - 1):
        triangle = kept[i - 1 : i + 2]
        x, y = grid.xy(kept[i])
        parts.append(
            f'<polygon points="{grid.path(triangle)}" fill="{INK}" fill-opacity="0.2"/>'
        )
        parts.append(
            f'<text x="{x:.1f}" y="{y - 8:.1f}" fill="{INK}" font-size="11" '
            f'text-anchor="middle" {FONT}>{triangle_area(*triangle):.0f}</text>'
        )

    parts.append(
        f'<polyline points="{grid.path(kept)}" fill="none" stroke="{INK}" stroke-width="2"/>'
    )
    parts += [
        f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3" fill="{INK}"/>'
        for x, y in map(grid.xy, kept)
    ]
    for triangle in dropped:
        x, y = grid.xy(triangle[1])
        parts.append(
            f'<polygon points="{grid.path(triangle)}" fill="{DROPPED}" fill-opacity="0.8" '
            f'stroke="{DROPPED}" stroke-width="1"/>'
        )
        parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3.5" fill="{DROPPED}"/>')
    return parts


def render() -> str:
    points = fixture()
    floors = level_floors()
    body = [
        part
        for index, level in enumerate(LEVELS)
        for part in row(points, level, floors[level], index * ROW_H)
    ]
    height = len(LEVELS) * ROW_H
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{height}" '
        f'viewBox="0 0 {WIDTH} {height}">\n' + "\n".join(body) + "\n</svg>\n"
    )


if __name__ == "__main__":
    OUTPUT.parent.mkdir(exist_ok=True)
    OUTPUT.write_text(render())
    print(OUTPUT)

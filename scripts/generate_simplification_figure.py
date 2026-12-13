"""
Generate the figure that shows how the elevation profile is simplified.

The Paterberg, from a recorded ride, is drawn four times. The first row is the
outline alone, every point with the triangle it forms with its two neighbours,
labelled with the triangle's area in m². The other rows fill every stretch in
the Barberfish color of its average grade at three Simplification levels: Off,
Mild and Max. Every stretch is labelled with its grade, in black or white by
APCA against the band, or in the theme's ink where there is no band.

The ride is resampled to one point every `SPACING_M` so each point can carry a
label; a route on the Karoo has its points a few metres apart.

The simplification here repeats the one in `ElevationSparkline.kt` (smallest
triangle first, neighbours measured again after each removal) for
illustration; the Kotlin code is the authority. The level floors are read from
`Settings.kt`, the colors from `GradeBands.kt`.

Outputs land in `docs/figures/simplification_{day,night}.svg`.

Usage
-----
uv run scripts/generate_simplification_figure.py
"""

from __future__ import annotations

import bisect
import csv
import re
from pathlib import Path

from palettes import _ALL_GRADE_BANDS, best_text_on_background

REPO = Path(__file__).resolve().parent.parent
SETTINGS_KT = (
    REPO / "app/src/main/kotlin/com/jpweytjens/barberfish/extension/Settings.kt"
)
PATERBERG_CSV = REPO / "scripts/fixtures/paterberg.csv"
OUTPUT = REPO / "docs/figures"

Point = tuple[float, float]

# Descent into the foot, the climb, the summit and the descent beyond.
WINDOW_M = (300.0, 1200.0)
SPACING_M = 50.0
LEVELS = ["Off", "Mild", "Max"]

# Ink for the line, dots and labels off the bands, per site theme.
THEMES = {"day": "#000000", "night": "#FFFFFF"}
WIDTH = 720
ROW_H = 170
PAD_X = 24
PAD_TOP = 40
PAD_BOTTOM = 4
ELEVATION_RANGE = (22.0, 82.0)
FONT = 'font-family="-apple-system, system-ui, sans-serif"'


def paterberg() -> list[Point]:
    """The Paterberg window, resampled every `SPACING_M`, as (distance, elevation) in m."""
    with PATERBERG_CSV.open() as file:
        rows = [
            (float(r["distance_m"]), float(r["elevation_m"]))
            for r in csv.DictReader(file)
        ]
    distances = [d for d, _ in rows]

    def elevation_at(x: float) -> float:
        j = bisect.bisect_left(distances, x)
        (d0, e0), (d1, e1) = rows[j - 1], rows[j]
        return e0 + (x - d0) / (d1 - d0) * (e1 - e0)

    low, high = WINDOW_M
    steps = int((high - low) / SPACING_M)
    return [
        (low + i * SPACING_M, elevation_at(low + i * SPACING_M))
        for i in range(steps + 1)
    ]


def level_floors() -> dict[str, float]:
    """The m² floor of each Simplification level of the Profile."""
    body = SETTINGS_KT.read_text().split("enum class ElevationSimplification")[1]
    return {
        label: float(area)
        for label, area in re.findall(r'"(\w+)", ([\d.]+)f', body)[:4]
    }


def triangle_area(a: Point, b: Point, c: Point) -> float:
    return 0.5 * abs((b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]))


def simplify(points: list[Point], min_area: float) -> list[Point]:
    """Drop the smallest triangle until every remaining one is at least `min_area`."""
    kept = list(points)
    while len(kept) > 2:
        areas = [triangle_area(*kept[i - 1 : i + 2]) for i in range(1, len(kept) - 1)]
        smallest = min(range(len(areas)), key=areas.__getitem__)
        if areas[smallest] >= min_area:
            break
        del kept[smallest + 1]
    return kept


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

    def path(self, points: list[Point]) -> str:
        return " ".join(f"{x:.1f},{y:.1f}" for x, y in map(self.xy, points))


def text(
    x: float, y: float, label: str, color: str, size: int, anchor: str = "middle"
) -> str:
    return (
        f'<text x="{x:.1f}" y="{y:.1f}" fill="{color}" font-size="{size}" '
        f'text-anchor="{anchor}" {FONT}>{label}</text>'
    )


def row(
    points: list[Point], title: str, top: float, ink: str, *, colored: bool
) -> list[str]:
    """One row: grade bands (or none), the line through `points`, its dots and labels."""
    grid = Row(points, top)
    parts = [text(PAD_X, top + 18, title, ink, 13, anchor="start")]
    for a, b in zip(points, points[1:]):
        grade = round((b[1] - a[1]) / (b[0] - a[0]) * 100) + 0.0
        (x1, y1), (x2, y2) = grid.xy(a), grid.xy(b)
        label_color = ink
        if colored:
            band = grade_color(grade)
            label_color = best_text_on_background(band)
            parts.append(
                f'<polygon points="{x1:.1f},{grid.floor} {x1:.1f},{y1:.1f} '
                f'{x2:.1f},{y2:.1f} {x2:.1f},{grid.floor}" fill="{band}" stroke="{band}" '
                f'stroke-width="0.6"/>'
            )
        parts.append(
            text((x1 + x2) / 2, grid.floor - 6, f"{grade:.0f}%", label_color, 11)
        )
    parts.append(
        f'<polyline points="{grid.path(points)}" fill="none" stroke="{ink}" stroke-width="2"/>'
    )
    parts += [
        f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3" fill="{ink}"/>'
        for x, y in map(grid.xy, points)
    ]
    return parts


def triangles(points: list[Point], top: float, ink: str) -> list[str]:
    """Every interior point's triangle with its neighbours, labelled with its area."""
    grid = Row(points, top)
    parts = []
    for i in range(1, len(points) - 1):
        triangle = points[i - 1 : i + 2]
        x, y = grid.xy(points[i])
        parts.append(
            f'<polygon points="{grid.path(triangle)}" fill="{ink}" fill-opacity="0.3"/>'
        )
        parts.append(text(x, y - 8, f"{triangle_area(*triangle):.0f}", ink, 11))
    return parts


def render(ink: str) -> str:
    points = paterberg()
    floors = level_floors()
    outline_title = (
        "Every point and its triangle, labelled with the triangle's area in m²"
    )
    body = triangles(points, 0, ink) + row(points, outline_title, 0, ink, colored=False)
    for index, level in enumerate(LEVELS, start=1):
        kept = simplify(points, floors[level])
        title = (
            "Off: every point kept"
            if level == "Off"
            else f"{level}: triangles under {floors[level]:.0f} m² dropped, "
            f"{len(kept)} points kept"
        )
        body += row(kept, title, index * ROW_H, ink, colored=True)
    height = (len(LEVELS) + 1) * ROW_H
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{height}" '
        f'viewBox="0 0 {WIDTH} {height}">\n' + "\n".join(body) + "\n</svg>\n"
    )


if __name__ == "__main__":
    OUTPUT.mkdir(exist_ok=True)
    for theme, ink in THEMES.items():
        path = OUTPUT / f"simplification_{theme}.svg"
        path.write_text(render(ink))
        print(path)

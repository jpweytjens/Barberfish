"""
Generate the figure that shows how the elevation profile is simplified.

The Paterberg, from a recorded ride, is drawn four times. The first row is the
outline alone, every point with the triangle it forms with its two neighbours,
labelled with the triangle's area in m². The other rows fill every stretch in
the Barberfish color of its average grade at three Simplification levels: Off,
Mild and Max. Every stretch is labelled with its grade, in black or white by
APCA against the band, or in data ink where there is no band.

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

import matplotlib.pyplot as plt
from figure_style import DATA_INK, REPO, band, save_pair, setup
from matplotlib.axes import Axes
from matplotlib.patches import Polygon
from palettes import best_text_on_background

SETTINGS_KT = (
    REPO / "app/src/main/kotlin/com/jpweytjens/barberfish/extension/Settings.kt"
)
PATERBERG_CSV = REPO / "scripts/fixtures/paterberg.csv"

Point = tuple[float, float]

# Descent into the foot, the climb, the summit and the descent beyond.
WINDOW_M = (300.0, 1200.0)
SPACING_M = 50.0
LEVELS = ["Off", "Mild", "Max"]
ELEVATION_RANGE = (14.0, 88.0)
LABEL_SIZE = 8
TITLE_SIZE = 9.5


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


def grade_percent(a: Point, b: Point) -> float:
    """The grade from `a` to `b`, rounded to the whole per cent it is labelled with."""
    return round((b[1] - a[1]) / (b[0] - a[0]) * 100) + 0.0


def profile(ax: Axes, points: list[Point], title: str, *, colored: bool) -> None:
    """Grade bands (or none) under the line through `points`, its dots and labels."""
    floor = ELEVATION_RANGE[0]
    for a, b in zip(points, points[1:]):
        grade = grade_percent(a, b)
        label_color = DATA_INK
        if colored:
            fill = band("BARBERFISH", grade, "FILL")
            label_color = best_text_on_background(fill)
            ax.fill_between(
                [a[0], b[0]],
                [a[1], b[1]],
                floor,
                color=fill,
                linewidth=0.6,
                edgecolor=fill,
            )
        ax.annotate(
            f"{grade:.0f}%",
            ((a[0] + b[0]) / 2, floor),
            xytext=(0, 4),
            textcoords="offset points",
            ha="center",
            va="bottom",
            fontsize=LABEL_SIZE,
            color=label_color,
        )
    distance, elevation = zip(*points)
    ax.plot(distance, elevation, color=DATA_INK, linewidth=1.6, zorder=3)
    ax.scatter(distance, elevation, s=12, color=DATA_INK, zorder=4)
    ax.set_title(title, loc="left", fontsize=TITLE_SIZE, color=DATA_INK)


def triangles(ax: Axes, points: list[Point]) -> None:
    """Every interior point's triangle with its neighbours, labelled with its area."""
    for i in range(1, len(points) - 1):
        triangle = points[i - 1 : i + 2]
        ax.add_patch(
            Polygon(triangle, closed=True, color=DATA_INK, alpha=0.3, linewidth=0)
        )
        ax.annotate(
            f"{triangle_area(*triangle):.0f}",
            points[i],
            xytext=(0, 5),
            textcoords="offset points",
            ha="center",
            va="bottom",
            fontsize=LABEL_SIZE,
            color=DATA_INK,
        )


def main() -> None:
    setup()
    points = paterberg()
    floors = level_floors()
    fig, axes = plt.subplots(
        len(LEVELS) + 1, 1, figsize=(7.2, 7.0), sharex=True, sharey=True
    )
    triangles(axes[0], points)
    profile(
        axes[0],
        points,
        "Every point and its triangle, labelled with the triangle's area in m²",
        colored=False,
    )
    for ax, level in zip(axes[1:], LEVELS):
        kept = simplify(points, floors[level])
        title = (
            "Off: every point kept"
            if level == "Off"
            else f"{level}: triangles under {floors[level]:.0f} m² dropped, "
            f"{len(kept)} points kept"
        )
        profile(ax, kept, title, colored=True)
    for ax in axes:
        ax.set_xlim(points[0][0], points[-1][0])
        ax.set_ylim(*ELEVATION_RANGE)
        ax.axis("off")
    fig.subplots_adjust(hspace=0.35)
    save_pair(fig, "simplification")


if __name__ == "__main__":
    main()

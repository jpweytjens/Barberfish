"""
Generate the figure that shows how the elevation profile is simplified.

The Paterberg, from a recorded ride, is drawn four times. The first row is the
outline alone, every point with the triangle it forms with its two neighbours,
labelled with the triangle's area in m². The second row is the foot of
the climb close up, stretched in height, since a triangle 100 m wide and 2 m
tall is a sliver at the scale of the whole climb. The other rows fill every stretch in
the Barberfish color of its average grade at three Simplification levels: Off,
Mild and Max. Every stretch is labelled with its grade, in black or white by
APCA against the band, or in data ink where there is no band.

The ride is resampled to one point every `SPACING_M` so each point can carry a
label; a route on the Karoo has its points a few metres apart.

The simplification here repeats the one in `ElevationSparkline.kt` (smallest
triangle first, neighbours measured again after each removal) for
illustration; the Kotlin code is the authority. The level floors are read from
`Settings.kt`, the colors from `GradeBands.kt`.

Outputs land in `docs/figures/simplification_{day,night}.svg`, and the phone
versions beside them: titles over two lines, grades without their % sign, and
the outline's grades left to the Off row.

Usage
-----
uv run scripts/generate_simplification_figure.py
"""

from __future__ import annotations

import bisect
import csv
import re

import matplotlib.pyplot as plt
from figure_style import (
    DATA_INK,
    PHONE_TEXT_PT,
    PHONE_WIDTH_IN,
    REPO,
    band,
    save_pair,
    setup,
)
from matplotlib.axes import Axes
from matplotlib.patches import Polygon
from palettes import best_text_on_background, parse_named_colors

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
# The foot, from the 29 m² triangle to where the climb starts.
CLOSE_UP_M = (400.0, 650.0)
# The Climber field's blue: of the app's own colors, it reads on white and on dark.
TRIANGLE_FILL = parse_named_colors()["CLIMBER_BLUE"]
LABEL_SIZE = 8
TITLE_SIZE = 9.5
PHONE_TITLE_SIZE = 9.75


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


def profile(
    ax: Axes, points: list[Point], title: str, *, colored: bool, phone: bool
) -> None:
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
        if phone and not colored:
            continue
        ax.annotate(
            f"{grade:.0f}" if phone else f"{grade:.0f}%",
            ((a[0] + b[0]) / 2, floor),
            xytext=(0, 3.5 if phone else 4),
            textcoords="offset points",
            ha="center",
            va="baseline" if phone else "bottom",
            fontsize=PHONE_TEXT_PT if phone else LABEL_SIZE,
            color=label_color,
        )
    distance, elevation = zip(*points)
    ax.plot(distance, elevation, color=DATA_INK, linewidth=1.6, zorder=3)
    ax.scatter(distance, elevation, s=12, color=DATA_INK, zorder=4)
    ax.set_title(
        title,
        loc="left",
        fontsize=PHONE_TITLE_SIZE if phone else TITLE_SIZE,
        color=DATA_INK,
    )


def triangles(ax: Axes, points: list[Point], *, phone: bool) -> None:
    """Every interior point's triangle with its neighbours, labelled with its area.

    Each triangle is filled, and its base, the shortcut the line takes once the
    point is dropped, is dotted. The label sits just above the triangle, over
    the higher of the point and its base.
    """
    for i in range(1, len(points) - 1):
        triangle = points[i - 1 : i + 2]
        ax.add_patch(
            Polygon(triangle, closed=True, color=TRIANGLE_FILL, alpha=0.85, linewidth=0)
        )
        first, (x, y), last = triangle
        base_y = first[1] + (x - first[0]) / (last[0] - first[0]) * (last[1] - first[1])
        ax.plot(
            [first[0], last[0]],
            [first[1], last[1]],
            color=DATA_INK,
            linewidth=0.8,
            linestyle=(0, (1.5, 1.5)),
        )
        ax.annotate(
            f"{triangle_area(*triangle):.0f}",
            (x, max(y, base_y)),
            xytext=(0, 4),
            textcoords="offset points",
            ha="center",
            va="bottom",
            fontsize=PHONE_TEXT_PT if phone else LABEL_SIZE,
            color=DATA_INK,
        )


def close_up(ax: Axes, points: list[Point], *, phone: bool) -> None:
    """The points in `CLOSE_UP_M` and their triangles, stretched in height."""
    near = [p for p in points if CLOSE_UP_M[0] <= p[0] <= CLOSE_UP_M[1]]
    triangles(ax, near, phone=phone)
    distance, elevation = zip(*near)
    ax.plot(distance, elevation, color=DATA_INK, linewidth=1.6, zorder=3)
    ax.scatter(distance, elevation, s=12, color=DATA_INK, zorder=4)
    ax.set_xlim(*CLOSE_UP_M)
    ax.set_ylim(min(elevation) - 0.5, max(elevation) + 1.5)
    ax.set_title(
        "The foot, marked above, stretched in height"
        + ("" if phone else " to show its triangles"),
        loc="left",
        fontsize=PHONE_TITLE_SIZE if phone else TITLE_SIZE,
        color=DATA_INK,
    )


def draw(*, phone: bool) -> None:
    points = paterberg()
    floors = level_floors()
    fig, axes = plt.subplots(
        len(LEVELS) + 2, 1, figsize=(PHONE_WIDTH_IN, 8.4) if phone else (7.2, 8.8)
    )
    triangles(axes[0], points, phone=phone)
    axes[0].plot(
        CLOSE_UP_M,
        [ELEVATION_RANGE[0]] * 2,
        color=DATA_INK,
        linewidth=1.2,
        solid_capstyle="butt",
    )
    close_up(axes[1], points, phone=phone)
    profile(
        axes[0],
        points,
        "Every point and its triangle,"
        + ("\n" if phone else " ")
        + "labelled with the triangle's area in m²",
        colored=False,
        phone=phone,
    )
    for ax, level in zip(axes[2:], LEVELS):
        kept = simplify(points, floors[level])
        title = (
            "Off: every point kept" + (", grades in %" if phone else "")
            if level == "Off"
            else f"{level}: triangles under {floors[level]:.0f} m² dropped,"
            + ("\n" if phone else " ")
            + f"{len(kept)} points kept"
        )
        profile(ax, kept, title, colored=True, phone=phone)
    for ax in axes:
        if ax is not axes[1]:
            ax.set_xlim(points[0][0], points[-1][0])
            ax.set_ylim(*ELEVATION_RANGE)
        ax.axis("off")
    if phone:
        fig.subplots_adjust(left=0, right=1, hspace=0.6)
    else:
        fig.subplots_adjust(hspace=0.35)
    save_pair(fig, "simplification", phone=phone)


def main() -> None:
    setup()
    draw(phone=False)
    draw(phone=True)


if __name__ == "__main__":
    main()

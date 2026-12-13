"""
Generate the figure that shows how the Grade field reads a slope.

Thirty metres up the steep part of the Paterberg, as the Karoo recorded them,
in its 0.2 m elevation steps, in data ink, like every label, on muted axes. Two lines run
through the samples: a dashed one in the Karoo's magenta from the first sample to the last,
the slope two points give, and the least squares fit through all of them, the
slope the Grade field shows, in the Barberfish band color of its grade. Each
line is labelled with its grade at its end.

The fit here repeats the one in `GradeSmoother.kt` for illustration; the
Kotlin code is the authority.

Outputs land in `docs/figures/grade_fit_{day,night}.svg`.

Usage
-----
uv run scripts/generate_grade_fit_figure.py
"""

from __future__ import annotations

import csv
import io
from pathlib import Path

import matplotlib

matplotlib.use("Agg")

import matplotlib.pyplot as plt
import numpy as np
import vanzelfsprekend as vzs
from palettes import _ALL_GRADE_BANDS
from vanzelfsprekend import palettes

REPO = Path(__file__).resolve().parent.parent
PATERBERG_CSV = REPO / "scripts/fixtures/paterberg.csv"
OUTPUT = REPO / "docs/figures"

# The Grade field's window, placed on the steepest stretch of the climb.
WINDOW_START_M = 748.4
WINDOW_M = 30.0

# Dark-ground values for the inks, from the vanzelfsprekend site's own
# dark theme (`docs_hooks.DARK_INKS`); untreated black takes the data ink.
DARK = {
    palettes.DATA_INK.lower(): "#d4d4d4",
    palettes.TEXT_INK.lower(): "#c3c3c3",
    palettes.LINE_INK.lower(): "#a4a4a4",
    "#000000": "#d4d4d4",
}


# The Karoo's magenta, its steepest grade band, marks the two-point line: of the
# Karoo's colors it reads best on white, and stays apart from the fit's band color.
KAROO_MAGENTA_GRADE = 20.0


def band(palette: str, grade_percent: float, ground: str) -> str:
    """A palette's band color for a grade, in its variant readable on `ground`."""
    bands = _ALL_GRADE_BANDS[f"{palette}_GRADE_BANDS_READABLE_{ground}"]
    return next(color for floor, color in bands if grade_percent >= floor)


def window() -> tuple[np.ndarray, np.ndarray]:
    """The samples in the window, distance from its start and elevation, in m."""
    with PATERBERG_CSV.open() as file:
        rows = [
            (float(r["distance_m"]), float(r["elevation_m"]))
            for r in csv.DictReader(file)
        ]
    kept = [
        (d - WINDOW_START_M, e) for d, e in rows if 0 <= d - WINDOW_START_M <= WINDOW_M
    ]
    distance, elevation = np.array(kept).T
    return distance, elevation


def render() -> str:
    distance, elevation = window()
    slope, intercept = np.polyfit(distance, elevation, 1)
    first_to_last = (elevation[-1] - elevation[0]) / (distance[-1] - distance[0])
    ends = distance[[0, -1]]

    fig, ax = plt.subplots(figsize=(5.6, 3.2))
    vzs.apply(ax, frame=(("nice", "loose"), "nice"), offset=(0, None))
    ax.plot(
        ends,
        elevation[[0, -1]],
        color=band("KAROO", KAROO_MAGENTA_GRADE, "LIGHT"),
        linewidth=1.6,
        linestyle=(0, (4, 3)),
    )
    ax.plot(
        ends,
        intercept + slope * ends,
        color=band("BARBERFISH", slope * 100, "LIGHT"),
        linewidth=2,
    )
    ax.scatter(distance, elevation, s=18, color=palettes.DATA_INK, zorder=3)
    vzs.line_labels(
        ax,
        labels=[
            f"first to last {first_to_last * 100:.1f}%",
            f"least squares {slope * 100:.1f}%",
        ],
        labelcolor=palettes.DATA_INK,
    )
    ax.tick_params(labelcolor=palettes.DATA_INK)
    vzs.xlabel(ax, "distance (m)", color=palettes.DATA_INK)
    vzs.ylabel(ax, "elevation (m)", color=palettes.DATA_INK)

    plt.rcParams["svg.hashsalt"] = "barberfish"
    svg = io.StringIO()
    fig.savefig(
        svg,
        format="svg",
        bbox_inches="tight",
        transparent=True,
        metadata={"Date": None},
    )
    plt.close(fig)
    return svg.getvalue()


def dark(svg: str) -> str:
    """The same figure with its inks and band color swapped for their dark-ground values."""
    distance, elevation = window()
    grade = np.polyfit(distance, elevation, 1)[0] * 100
    swaps = DARK | {
        band(palette, value, "LIGHT").lower(): band(palette, value, "DARK")
        for palette, value in [("BARBERFISH", grade), ("KAROO", KAROO_MAGENTA_GRADE)]
    }
    for light, night in swaps.items():
        svg = svg.replace(light, night).replace(light.upper(), night)
    return svg


if __name__ == "__main__":
    OUTPUT.mkdir(exist_ok=True)
    day = render()
    for theme, svg in {"day": day, "night": dark(day)}.items():
        path = OUTPUT / f"grade_fit_{theme}.svg"
        path.write_text(svg)
        print(path)

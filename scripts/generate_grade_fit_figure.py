"""
Generate the figure that shows how the Grade field reads a slope.

Thirty metres up the steep part of the Paterberg, as the Karoo recorded them,
in its 0.2 m elevation steps, in data ink on muted axes. Two lines run
through the samples: a dashed one in line ink from the first sample to the last, the slope two points give, and the least squares
fit through all of them, the slope the Grade field shows, in the Barberfish
band color of its grade. Each line is labelled at its end, in its own color.

The fit here repeats the one in `GradeSmoother.kt` for illustration; the
Kotlin code is the authority.

Outputs land in `docs/figures/grade_fit_{day,night}.svg`, and the phone versions,
which label the lines inside the plot, beside them.

Usage
-----
uv run scripts/generate_grade_fit_figure.py
"""

from __future__ import annotations

import csv
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np
import vanzelfsprekend as vzs
from figure_style import (
    DATA_INK,
    LINE_INK,
    PHONE_TEXT_PT,
    PHONE_WIDTH_IN,
    band,
    save_pair,
    setup,
)

PATERBERG_CSV = Path(__file__).resolve().parent / "fixtures/paterberg.csv"

# The Grade field's window, placed on the steepest stretch of the climb.
WINDOW_START_M = 748.4
WINDOW_M = 30.0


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


def draw(*, phone: bool) -> None:
    distance, elevation = window()
    slope, intercept = np.polyfit(distance, elevation, 1)
    first_to_last = (elevation[-1] - elevation[0]) / (distance[-1] - distance[0])
    ends = distance[[0, -1]]
    fit_color = band("BARBERFISH", slope * 100, "LIGHT")

    fig, ax = plt.subplots(figsize=(PHONE_WIDTH_IN, 3.2) if phone else (5.6, 3.2))
    if phone:
        fig.subplots_adjust(left=0.08, right=0.98)
    vzs.apply(ax, frame=(("inside", "loose"), "inside"), offset=(0, None))
    ax.plot(
        ends,
        elevation[[0, -1]],
        color=LINE_INK,
        linewidth=1.6,
        linestyle=(0, (4, 3)),
    )
    ax.plot(ends, intercept + slope * ends, color=fit_color, linewidth=2)
    ax.scatter(distance, elevation, s=18, color=DATA_INK, zorder=3)
    labels = [
        f"first to last {first_to_last * 100:.1f}%",
        f"least squares {slope * 100:.1f}%",
    ]
    if phone:
        # Beside the plot the labels would take a third of the width.
        middle = ends.mean()
        ax.annotate(
            labels[0],
            (middle, elevation[0] + first_to_last * (middle - ends[0])),
            xytext=(-8, 8),
            textcoords="offset points",
            ha="right",
            color=LINE_INK,
        )
        ax.annotate(
            labels[1],
            (middle, intercept + slope * middle),
            xytext=(8, -18),
            textcoords="offset points",
            color=fit_color,
        )
    else:
        vzs.line_labels(ax, labels=labels)
    ax.tick_params(labelcolor=DATA_INK)
    vzs.xlabel(ax, "distance (m)", color=DATA_INK)
    vzs.ylabel(ax, "elevation (m)", color=DATA_INK)
    dark_colors = {fit_color: band("BARBERFISH", slope * 100, "DARK")}
    save_pair(fig, "grade_fit", dark_colors, phone=phone)


def main() -> None:
    setup()
    draw(phone=False)
    with plt.rc_context({"font.size": PHONE_TEXT_PT}):
        draw(phone=True)


if __name__ == "__main__":
    main()

"""
Generate the figure that shows the lightness of every grade band.

Four grade palettes, Barberfish, Karoo, Garmin and HSLuv, as small multiples
on one band axis and one lightness axis. Each band is a dot in its own color
at its HSLuv lightness, joined to its neighbours, so a step between
neighbours is a step in height. Band 0 is the band that holds flat road;
climbs count up from it and descents down, so a palette without descents
lines up with Barberfish's climb side.

Outputs land in `docs/figures/band_lightness_{day,night}.svg`, and the phone
versions beside them.

Usage
-----
uv run scripts/generate_band_lightness_figure.py
"""

from __future__ import annotations

import hsluv
import matplotlib.pyplot as plt
import vanzelfsprekend as vzs
from figure_style import (
    DATA_INK,
    LINE_INK,
    PHONE_TEXT_PT,
    PHONE_WIDTH_IN,
    TEXT_INK,
    save_pair,
    setup,
)
from palettes import GRADE_BANDS_BY_KOTLIN_NAME

PALETTES = {
    "BARBERFISH": "Barberfish",
    "KAROO": "Karoo",
    "GARMIN": "Garmin",
    "HSLUV": "HSLuv",
}


def bands(palette: str) -> list[tuple[int, float, str]]:
    """Each band's number, counted from the flat band, its lightness and color."""
    floors = sorted(GRADE_BANDS_BY_KOTLIN_NAME[f"{palette}_GRADE_BANDS"])
    flat = max(i for i, (floor, _) in enumerate(floors) if floor <= 0)
    return [
        (i - flat, hsluv.hex_to_hsluv(color)[2], color)
        for i, (_, color) in enumerate(floors)
    ]


def draw(*, phone: bool) -> None:
    size = (PHONE_WIDTH_IN, 3.9) if phone else (7.2, 5.2)
    fig, axes = plt.subplots(2, 2, figsize=size)
    if phone:
        fig.subplots_adjust(left=0.09, right=0.99, wspace=0.15)
    for ax, (palette, name) in zip(axes.flat, PALETTES.items(), strict=True):
        numbers, lightness, colors = zip(*bands(palette), strict=True)
        ax.plot(numbers, lightness, color=LINE_INK, linewidth=1, zorder=1)
        ax.scatter(
            numbers,
            lightness,
            s=50 if phone else 90,
            c=colors,
            edgecolors=DATA_INK,
            linewidths=0.5,
            zorder=2,
        )
        # The lightness scale runs from black to white: anchor the frame at both.
        ax.scatter([0, 0], [0, 100], alpha=0)
        ax.set_title(name, loc="right", color=TEXT_INK)
    vzs.small_multiples(
        axes.flat,
        frame=("inside", "flexible"),
        n=4 if phone else None,
        xlabel="band (0 is flat)",
        ylabel="lightness" if phone else "lightness (HSLuv L)",
    )
    save_pair(fig, "band_lightness", phone=phone)


def main() -> None:
    setup()
    draw(phone=False)
    with plt.rc_context({"font.size": PHONE_TEXT_PT}):
        draw(phone=True)


if __name__ == "__main__":
    main()

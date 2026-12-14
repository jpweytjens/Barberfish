"""
Shared style for the docs figures: font, inks, palette bands and the day/night pair.

Every figure is drawn once on a light ground with vanzelfsprekend's inks, then
saved a second time for a dark ground by swapping those inks, and any band
color passed in, for their dark-ground values. Text is set in IBM Plex Sans,
the site's own font, and written into the SVG as outlines, so a reader needs
no font installed. Generating a figure does: install it with
`brew install --cask font-ibm-plex-sans`.

Usage
-----
>>> from figure_style import DATA_INK, save_pair, setup
>>> setup()
"""

from __future__ import annotations

import io
from pathlib import Path

import matplotlib

matplotlib.use("Agg")

import matplotlib.pyplot as plt
from matplotlib import font_manager
from palettes import _ALL_GRADE_BANDS
from vanzelfsprekend import palettes as ink

REPO = Path(__file__).resolve().parent.parent
OUTPUT = REPO / "docs/figures"
FONT = "IBM Plex Sans"
FONT_FILES = Path.home() / "Library/Fonts"

DATA_INK = ink.DATA_INK
TEXT_INK = ink.TEXT_INK
LINE_INK = ink.LINE_INK

# Dark-ground values for the inks, from the vanzelfsprekend site's own
# dark theme (`docs_hooks.DARK_INKS`).
DARK_INKS = {
    DATA_INK: "#d4d4d4",
    TEXT_INK: "#c3c3c3",
    LINE_INK: "#a4a4a4",
}


def setup() -> None:
    """Load IBM Plex Sans and set it, with outlined text, for every figure."""
    for path in FONT_FILES.glob("IBMPlexSans-*.otf"):
        font_manager.fontManager.addfont(path)
    try:
        font_manager.findfont(FONT, fallback_to_default=False)
    except ValueError as missing:
        raise SystemExit(
            f"{FONT} is not installed: brew install --cask font-ibm-plex-sans"
        ) from missing
    plt.rcParams.update(
        {
            "font.family": FONT,
            "svg.fonttype": "path",
            "svg.hashsalt": "barberfish",
        }
    )


def band(palette: str, grade_percent: float, ground: str) -> str:
    """A grade palette's band color for a grade.

    `ground` is "FILL" for the color the band paints, or "LIGHT" or "DARK" for
    its variant readable as a line or text on that ground.
    """
    name = f"{palette}_GRADE_BANDS" + (
        "" if ground == "FILL" else f"_READABLE_{ground}"
    )
    return next(
        color for floor, color in _ALL_GRADE_BANDS[name] if grade_percent >= floor
    )


def save_pair(
    fig: plt.Figure, name: str, dark_colors: dict[str, str] | None = None
) -> None:
    """Save `fig` as `<name>_day.svg` and `<name>_night.svg` in `docs/figures`.

    The night file swaps the inks, and every color in `dark_colors`, for its
    dark-ground value; every other color stays as drawn.
    """
    svg = io.StringIO()
    fig.savefig(
        svg,
        format="svg",
        bbox_inches="tight",
        transparent=True,
        metadata={"Date": None},
    )
    plt.close(fig)
    day = svg.getvalue()
    night = day
    for light, dark in (DARK_INKS | (dark_colors or {})).items():
        night = night.replace(light.lower(), dark).replace(light.upper(), dark)
    OUTPUT.mkdir(exist_ok=True)
    for theme, text in {"day": day, "night": night}.items():
        path = OUTPUT / f"{name}_{theme}.svg"
        path.write_text(text)
        print(path)

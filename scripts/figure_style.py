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
from matplotlib.path import Path as Outline
from matplotlib.textpath import TextPath
from matplotlib.transforms import Affine2D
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


# A phone version is drawn for a 360 px wide screen, with its text at 12 px; matplotlib
# counts in points, 0.75 to a pixel. The site shows `<name>_phone.svg` in place of
# `<name>.svg` on a phone (`phone_version` in `site/prepare.py`).
PHONE_WIDTH_IN = 3.75
PHONE_TEXT_PT = 9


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


def outlined_text(
    text: str,
    x: float,
    baseline: float,
    *,
    size: float,
    color: str,
    weight: int = 400,
    centered: bool = True,
) -> str:
    """`text` as an SVG path, for the SVGs written by hand: centered on `x` or from it.

    Outlines leave a browser no font to pick; run `setup` first.
    """
    font = font_manager.FontProperties(family=FONT, weight=weight)
    path = TextPath((0, 0), text, size=size, prop=font)
    extents = path.get_extents()
    left = x - (extents.x0 + extents.x1) / 2 if centered else x
    placed = path.transformed(Affine2D().scale(1, -1).translate(left, baseline))
    command = {
        Outline.MOVETO: "M",
        Outline.LINETO: "L",
        Outline.CURVE3: "Q",
        Outline.CURVE4: "C",
    }
    data = "".join(
        "Z"
        if code == Outline.CLOSEPOLY
        else command[code] + " ".join(f"{value:.2f}" for value in points)
        for points, code in placed.iter_segments(simplify=False)
    )
    return f'<path d="{data}" fill="{color}" />'


def save_pair(
    fig: plt.Figure,
    name: str,
    dark_colors: dict[str, str] | None = None,
    *,
    phone: bool = False,
) -> None:
    """Save `fig` as `<name>_day.svg` and `<name>_night.svg` in `docs/figures`,
    or as `<name>_day_phone.svg` and `<name>_night_phone.svg`.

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
        path = OUTPUT / f"{name}_{theme}{'_phone' if phone else ''}.svg"
        path.write_text(text)
        print(path)

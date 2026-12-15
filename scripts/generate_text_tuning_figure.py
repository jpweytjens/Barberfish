"""
Generate the Text mode tuning strips for site/pages/color-tuning.md.

The Wahoo (legacy) power zones drawn as text on each Karoo theme, as designed
and as Text mode tunes them for that background: four strips, laid out in the
page's table like the data field screenshots. On the dark theme the navy Z2
is lifted, on the light theme the yellow Z5 darkened. Colors come from the
same ``*ColorsReadable*`` lists the palette previews use. The labels are
outlines, like the text in the docs figures, so no browser picks their font.

Outputs land in ``docs/palettes/text-tuning-wahoo-legacy-{dark,light}-{designed,tuned}.svg``.

Usage
-----
uv run scripts/generate_text_tuning_figure.py
"""

from __future__ import annotations

from pathlib import Path

from figure_style import FONT, setup
from generate_palette_previews import FONT_WEIGHT
from matplotlib.font_manager import FontProperties
from matplotlib.path import Path as Outline
from matplotlib.textpath import TextPath
from matplotlib.transforms import Affine2D
from palettes import DATAFIELD_BG_DARK, DATAFIELD_BG_LIGHT, PALETTES_BY_KOTLIN_NAME

PALETTE = "wahooLegacyPowerColors"
CELL_W = 44
CELL_H = 40
FONT_SIZE = 20


def outline(label: str, x: float, baseline: float) -> str:
    """`label` as SVG path data, centered on `x`."""
    font = FontProperties(family=FONT, weight=FONT_WEIGHT)
    path = TextPath((0, 0), label, size=FONT_SIZE, prop=font)
    extents = path.get_extents()
    center = (extents.x0 + extents.x1) / 2
    placed = path.transformed(Affine2D().scale(1, -1).translate(x - center, baseline))
    command = {
        Outline.MOVETO: "M",
        Outline.LINETO: "L",
        Outline.CURVE3: "Q",
        Outline.CURVE4: "C",
    }
    return "".join(
        "Z"
        if code == Outline.CLOSEPOLY
        else command[code] + " ".join(f"{value:.2f}" for value in points)
        for points, code in placed.iter_segments(simplify=False)
    )


def strip_svg(background: str, colors: list[str]) -> str:
    width = CELL_W * len(colors)
    labels = "".join(
        f'<path d="{outline(f"Z{i + 1}", (i + 0.5) * CELL_W, CELL_H / 2 + FONT_SIZE * 0.35)}" '
        f'fill="{color}" />'
        for i, color in enumerate(colors)
    )
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{CELL_H}" '
        f'viewBox="0 0 {width} {CELL_H}">'
        f'<rect width="{width}" height="{CELL_H}" fill="{background}" />'
        f"{labels}</svg>\n"
    )


def main() -> None:
    setup()
    designed = PALETTES_BY_KOTLIN_NAME[PALETTE]
    strips = {
        "dark-designed": (DATAFIELD_BG_DARK, designed),
        "dark-tuned": (
            DATAFIELD_BG_DARK,
            PALETTES_BY_KOTLIN_NAME[f"{PALETTE}ReadableDark"],
        ),
        "light-designed": (DATAFIELD_BG_LIGHT, designed),
        "light-tuned": (
            DATAFIELD_BG_LIGHT,
            PALETTES_BY_KOTLIN_NAME[f"{PALETTE}ReadableLight"],
        ),
    }
    out = Path(__file__).resolve().parent.parent / "docs" / "palettes"
    for name, (background, colors) in strips.items():
        (out / f"text-tuning-wahoo-legacy-{name}.svg").write_text(
            strip_svg(background, colors)
        )


if __name__ == "__main__":
    main()

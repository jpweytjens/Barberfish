"""Check that every text color pasted into the Kotlin sources is still what the script computes.

`apca_hsluv.py` prints the lists and they are pasted by hand, so a designed color can change
without its text variants. Fix a failure by running that script and pasting its output.
"""

import pytest
from palettes import (
    DATAFIELD_BG_DARK,
    DATAFIELD_BG_LIGHT,
    GRADE_BANDS_BY_KOTLIN_NAME,
    PALETTES_BY_KOTLIN_NAME,
    adjust_for_readability,
    base_palette_names,
    grade_band_names,
    parse_named_colors,
)

GROUNDS = {"Dark": DATAFIELD_BG_DARK, "Light": DATAFIELD_BG_LIGHT}
NAMED = parse_named_colors()
# The single colors with a text variant for at least one ground.
NAMED_BASES = sorted({n.split("_TEXT_ON_")[0] for n in NAMED if "_TEXT_ON_" in n})


@pytest.mark.parametrize("ground", GROUNDS)
@pytest.mark.parametrize("name", base_palette_names())
def test_zone_palette(name: str, ground: str) -> None:
    pasted = PALETTES_BY_KOTLIN_NAME[f"{name}TextOn{ground}"]
    designed = PALETTES_BY_KOTLIN_NAME[name]
    assert pasted == [adjust_for_readability(c, GROUNDS[ground]) for c in designed]


@pytest.mark.parametrize("ground", GROUNDS)
@pytest.mark.parametrize("name", grade_band_names())
def test_grade_bands(name: str, ground: str) -> None:
    pasted = GRADE_BANDS_BY_KOTLIN_NAME[f"{name}_TEXT_ON_{ground.upper()}"]
    designed = GRADE_BANDS_BY_KOTLIN_NAME[name]
    assert pasted == [
        (threshold, adjust_for_readability(c, GROUNDS[ground]))
        for threshold, c in designed
    ]


@pytest.mark.parametrize("ground", GROUNDS)
@pytest.mark.parametrize("name", NAMED_BASES)
def test_named_color(name: str, ground: str) -> None:
    """A ground without a variant uses the designed color, which must then pass as it is."""
    pasted = NAMED.get(f"{name}_TEXT_ON_{ground.upper()}", NAMED[name])
    assert pasted == adjust_for_readability(NAMED[name], GROUNDS[ground])


def test_the_sources_were_read() -> None:
    assert base_palette_names() and grade_band_names() and NAMED_BASES

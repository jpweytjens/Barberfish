"""
Generate the exploded view of the map layers for site/pages/map-drawing.md.

Two stacks side by side, Narrow and Wide, the same drawing with only the top
two sheets changed. Each pulls four sheets apart from the bottom up: the map,
the Karoo's route line with one of its chevrons, the grade map's line, and the
grade map's chevrons, which the app draws as symbols above its lines. At Narrow
that top sheet stays empty, since Narrow draws no chevrons of its own. Under
each stack, in the same column, the layers lie flat as the rider sees them from
above: at Narrow the chevron's wings show either side of the grade map's line,
at Wide the line covers the chevron and the grade map draws its own, in the
same place. A hairline and a wider gap set the views apart from the stacks,
since they are not another layer. The labels sit between
the columns, on the rows they name, so the figure needs no legend.

The sheets are tilted straight back in one-point perspective, the route running
away from the reader as a road does, so the figure is symmetric and the
chevron's wings stay level. Every layer is drawn once, as outlines on a flat
sheet, and placed through a projection: perspective for the stacks, a plain
scale for the views from above.

The figure is an illustration: both chevrons take the shape of our own, the
grade map's drawable ``ic_climber_chevron_f5e313.xml``, the Karoo's flattened
and with shorter wings to sit on a 13 px line. Line widths are in map pixels as
measured on a Karoo 3 at zoom 15: the route line 13 px with its casing, Narrow
13 and Wide 47. The road is drawn a little wider than the line, as a road
usually is at that zoom. The map keeps its day colors in both themes, since the
Karoo has no dark map; the labels and sheet edges swap to their dark-ground
inks.

Outputs land in ``docs/figures/map_layers_{day,night}.svg``.

Usage
-----
uv run scripts/generate_map_layers_figure.py
"""

from __future__ import annotations

import math
from collections.abc import Callable

from figure_style import (
    DARK_INKS,
    LINE_INK,
    OUTPUT,
    TEXT_INK,
    band,
    outlined_text,
    setup,
)

Point = tuple[float, float]
Projection = Callable[[Point], Point]

BASEMAP = "#DCD5D0"
ROAD = "#FFFFFF"
ROAD_EDGE = "#B5ADA8"
CASING = "#000000"
ROUTE_YELLOW = "#FFEA00"
OWN_YELLOW = "#F5E313"  # the Barberfish palette's chevron

# The chevron drawable's outline, in its 25 x 17 viewport.
CHEVRON_POINTS = [
    (12.5, 2.87),
    (22.1, 9.35),
    (22.1, 14.13),
    (12.5, 7.65),
    (2.9, 14.13),
    (2.9, 9.35),
]
CHEVRON_CENTER = (12.5, 8.5)
CHEVRON_WIDTH = 22.1 - 2.9
# A flatter variant, thinner in the arm, for the Karoo's chevron on a 13 px line.
THIN_RISE = 3.6
THIN_ARM = 2.6
THIN_POINTS = [
    (12.5, 2.87),
    (22.1, 2.87 + THIN_RISE),
    (22.1, 2.87 + THIN_RISE + THIN_ARM),
    (12.5, 2.87 + THIN_ARM),
    (2.9, 2.87 + THIN_RISE + THIN_ARM),
    (2.9, 2.87 + THIN_RISE),
]
THIN_CENTER = (12.5, 2.87 + (THIN_RISE + THIN_ARM) / 2)

# Map pixels. Widths include the casing; y grows towards the reader.
CASING_WIDTH = 2
ROUTE_WIDTH = 13
WIDTHS = {"Narrow": 13, "Wide": 47}
KAROO_CHEVRON = (0, 36, ROUTE_YELLOW, True)  # y on the sheet, width across, color, thin
OWN_CHEVRON = (0, 30, OWN_YELLOW, False)  # where the Karoo's sits
ROAD_WIDTH = 17
SHEET = (110, 170)
ROUTE_HALF_LENGTH = 58  # leaves room for Wide's rounded ends on the sheet
GRADE_STRETCHES = [(58, 20, 1.0), (20, -20, 3.0), (-20, -58, 9.0)]

# The perspective: a sheet tilted back by TILT, seen from CAMERA map pixels away.
TILT = math.radians(52)
CAMERA = 500

LABEL_SIZE = 13
CENTER_X = 200
COLUMN_X = {"Narrow": CENTER_X - 130, "Wide": CENTER_X + 130}
HEADER_Y = 16
SHEET_Y = {"chevrons": 84, "grade": 194, "karoo": 304, "map": 414}
VIEW_Y = 610
RULE_Y = 502  # between the stacks and the views from above, which are not a layer
VIEW_SCALE = 1.5
VIEW_HALF = (40, 55)
WIDTH = 2 * CENTER_X


def perspective(center: Point) -> Projection:
    def project(point: Point) -> Point:
        x, y = point
        depth = CAMERA / (CAMERA - y * math.sin(TILT))
        return center[0] + x * depth, center[1] + y * math.cos(TILT) * depth

    return project


def flat(center: Point) -> Projection:
    return lambda point: (
        center[0] + point[0] * VIEW_SCALE,
        center[1] + point[1] * VIEW_SCALE,
    )


def polygon(points: list[Point], project: Projection, color: str, **stroke: str) -> str:
    d = "M" + " L".join(f"{x:.2f} {y:.2f}" for x, y in map(project, points)) + "Z"
    extra = "".join(
        f' {key.replace("_", "-")}="{value}"' for key, value in stroke.items()
    )
    return f'<path d="{d}" fill="{color}"{extra} />'


def rectangle(half_width: float, top: float, bottom: float) -> list[Point]:
    return [
        (-half_width, top),
        (half_width, top),
        (half_width, bottom),
        (-half_width, bottom),
    ]


def capsule(width: float, start: float, end: float) -> list[Point]:
    """A stretch of line along the route with rounded ends, from `start` up to `end`."""
    radius = width / 2
    far = [(radius * math.cos(a), end - radius * math.sin(a)) for a in _arc(0, math.pi)]
    near = [
        (radius * math.cos(a), start - radius * math.sin(a))
        for a in _arc(math.pi, 2 * math.pi)
    ]
    return far + near


def _arc(start: float, end: float, steps: int = 12) -> list[float]:
    return [start + (end - start) * i / steps for i in range(steps + 1)]


def chevron(
    project: Projection, y: float, across: float, color: str, thin: bool
) -> str:
    """A chevron `across` map pixels wide, its outline as wide as a line's casing."""
    scale = across / CHEVRON_WIDTH
    points, (cx, cy) = (
        (THIN_POINTS, THIN_CENTER) if thin else (CHEVRON_POINTS, CHEVRON_CENTER)
    )
    shape = [((px - cx) * scale, y + (py - cy) * scale) for px, py in points]
    near, far = project((0, y)), project((1, y))
    outline = 2 * CASING_WIDTH * (far[0] - near[0])
    return polygon(
        shape,
        project,
        CASING,
        stroke=CASING,
        stroke_width=f"{outline:.2f}",
        stroke_linejoin="round",
    ) + polygon(shape, project, color)


def road(project: Projection) -> str:
    half_d = SHEET[1] / 2
    return polygon(
        rectangle(ROAD_WIDTH / 2 + 1, -half_d, half_d), project, ROAD_EDGE
    ) + polygon(rectangle(ROAD_WIDTH / 2, -half_d, half_d), project, ROAD)


def karoo_line(project: Projection) -> str:
    return (
        polygon(
            capsule(ROUTE_WIDTH, ROUTE_HALF_LENGTH, -ROUTE_HALF_LENGTH), project, CASING
        )
        + polygon(
            capsule(
                ROUTE_WIDTH - 2 * CASING_WIDTH, ROUTE_HALF_LENGTH, -ROUTE_HALF_LENGTH
            ),
            project,
            ROUTE_YELLOW,
        )
        + chevron(project, *KAROO_CHEVRON)
    )


def grade_line(project: Projection, setting: str) -> str:
    width = WIDTHS[setting]
    stretches = "".join(
        polygon(
            capsule(width - 2 * CASING_WIDTH, start, end),
            project,
            band("BARBERFISH", grade, "FILL"),
        )
        for start, end, grade in GRADE_STRETCHES
    )
    casing = polygon(
        capsule(width, ROUTE_HALF_LENGTH, -ROUTE_HALF_LENGTH), project, CASING
    )
    return casing + stretches


def own_chevrons(project: Projection, setting: str) -> str:
    """The grade map's own chevrons, drawn only at Wide."""
    return chevron(project, *OWN_CHEVRON) if setting == "Wide" else ""


def sheet(
    center: Point, content: Callable[[Projection], str], *, ground: str | None
) -> str:
    project = perspective(center)
    half_w, half_d = SHEET[0] / 2, SHEET[1] / 2
    edge = rectangle(half_w, -half_d, half_d)
    fill = ground or LINE_INK
    opacity = {} if ground else {"fill_opacity": "0.06"}
    return polygon(
        edge, project, fill, stroke=LINE_INK, stroke_width="1", **opacity
    ) + content(project)


def view(setting: str) -> str:
    """The layers flat, as the rider sees them from above."""
    center = (COLUMN_X[setting], VIEW_Y)
    project = flat(center)
    half_w, half_h = VIEW_HALF
    left, top = project((-half_w, -half_h))
    size = f'width="{2 * half_w * VIEW_SCALE}" height="{2 * half_h * VIEW_SCALE}"'
    frame = f'x="{left}" y="{top}" {size} rx="6"'
    clip_id = f"view{setting}"
    content = (
        f'<rect {frame} fill="{BASEMAP}" />'
        + road(project)
        + karoo_line(project)
        + grade_line(project, setting)
        + own_chevrons(project, setting)
    )
    return (
        f'<clipPath id="{clip_id}"><rect {frame} /></clipPath>'
        f'<g clip-path="url(#{clip_id})">{content}</g>'
        f'<rect {frame} fill="none" stroke="{LINE_INK}" stroke-width="1" />'
    )


def stack(setting: str) -> str:
    x = COLUMN_X[setting]
    return (
        outlined_text(setting, x, HEADER_Y, size=LABEL_SIZE, color=TEXT_INK, weight=600)
        + sheet((x, SHEET_Y["map"]), road, ground=BASEMAP)
        + sheet((x, SHEET_Y["karoo"]), karoo_line, ground=None)
        + sheet(
            (x, SHEET_Y["grade"]),
            lambda project: grade_line(project, setting),
            ground=None,
        )
        + sheet(
            (x, SHEET_Y["chevrons"]),
            lambda project: own_chevrons(project, setting),
            ground=None,
        )
        + view(setting)
    )


def label(lines: list[str], center_y: float) -> str:
    leading = LABEL_SIZE * 1.3
    top = center_y - (len(lines) - 1) * leading / 2 + LABEL_SIZE * 0.35
    return "".join(
        outlined_text(
            line, CENTER_X, top + i * leading, size=LABEL_SIZE, color=TEXT_INK
        )
        for i, line in enumerate(lines)
    )


def figure() -> str:
    height = VIEW_Y + VIEW_HALF[1] * VIEW_SCALE + 4
    body = (
        stack("Narrow")
        + stack("Wide")
        + f'<line x1="0" y1="{RULE_Y}" x2="{WIDTH}" y2="{RULE_Y}" stroke="{LINE_INK}" stroke-width="1" />'
        + label(["Grade map's", "chevrons"], SHEET_Y["chevrons"])
        + label(["Grade map's line"], SHEET_Y["grade"])
        + label(["Karoo's line", "and chevron"], SHEET_Y["karoo"])
        + label(["Map"], SHEET_Y["map"])
        + label(["Seen from above"], VIEW_Y)
    )
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{height:.0f}" '
        f'viewBox="0 0 {WIDTH} {height:.0f}">{body}</svg>\n'
    )


def main() -> None:
    setup()
    day = figure()
    night = day
    for light, dark in DARK_INKS.items():
        night = night.replace(light, dark)
    OUTPUT.mkdir(exist_ok=True)
    for theme, svg in {"day": day, "night": night}.items():
        target = OUTPUT / f"map_layers_{theme}.svg"
        target.write_text(svg)
        print(target)


if __name__ == "__main__":
    main()

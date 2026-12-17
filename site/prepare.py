"""Assemble the site's docs folder from its pages and the repo's images, adapting the pages'
GitHub-style layout (day/night <picture> pairs, image tables)."""

import datetime
import functools
import json
import os
import re
import shutil
import urllib.request
import xml.etree.ElementTree as ElementTree
from pathlib import Path

SITE = Path(__file__).parent
REPO = SITE.parent
OUT = SITE / "build" / "docs"
# The config Zensical reads: zensical.source.toml without the pages that are not out yet. It has
# Zensical's default name, so that a bare `zensical serve` reads it too, and sits beside the
# original because Zensical reads the paths in it from the config's own folder.
CONFIG = SITE / "zensical.toml"
ICONS = SITE / "build" / "icons" / "barberfish"
DRAWABLES = REPO / "app/src/main/res/drawable"
# The app's own icons, for the cards that point at its sections: `:barberfish-section-hud:`.
APP_ICONS = (
    "section_fields",
    "section_hud",
    "section_map",
    "section_grid",
    "section_bug_report",
    "section_files",
    "section_palette",
    "grade",
)
ANDROID = "{http://schemas.android.com/apk/res/android}"
RELEASES = "https://api.github.com/repos/jpweytjens/barberfish/releases/latest"
RELEASE_LIST = (
    "https://api.github.com/repos/jpweytjens/barberfish/releases?per_page=100"
)
BETA_RELEASES = "https://api.github.com/repos/jpweytjens/Betafish/releases/latest"
BETA_APK = (
    "https://github.com/jpweytjens/Betafish/releases/latest/download/barberfish.apk"
)
# The images the pages show, kept in docs/ where the capture and render scripts write them.
IMAGES = ("figures", "palettes", "screenshots")

TABLE = re.compile(r"<table>(.*?)</table>", re.S)
ROW = re.compile(r"<tr>(.*?)</tr>", re.S)
CELL = re.compile(r"<td[^>]*>(.*?)</td>", re.S)
LABELLED_CELL = re.compile(r"<(td|th)[^>]*>(.*?)</\1>", re.S)
SETTINGS = re.compile(r"^\| Setting \| Effect \|\n\|[-| ]+\|\n((?:\|.*\|\n?)+)", re.M)
# A screenshot with an .mp4 of the same name beside it: the site plays the clip, GitHub keeps the still.
SCREENSHOT = re.compile(
    r'<img src="((?:\.\./)?screenshots/)([\w-]+)\.jpg"[^>]*?alt="([^"]*)"[^>]*>'
)
# A day/night pair as GitHub shows it: the night shot for a dark scheme, the day shot otherwise.
PICTURE = re.compile(
    r'<picture><source media="\(prefers-color-scheme: dark\)" srcset="([^"]+)">'
    r'<img src="([^"]+)"([^>]*)></picture>'
)
# A figure that may have a phone version beside it, `<name>_phone.svg`.
FIGURE = re.compile(r'<img src="((?:\.\./)?)((?:figures|palettes)/[\w-]+)\.svg"[^>]*>')
MODE = re.compile(r'class="(bf-day|bf-night)"')
# Text that names the theme of a pair's shot. GitHub can switch only images, so the docs name the
# theme of the shot it shows by default, the <img> one; the site names the shot on screen.
OTHER_MODE = {"Light mode": "Dark mode", "Dark mode": "Light mode"}
MODE_TEXT = re.compile(r"(?<=>)(Light mode|Dark mode)(?=[^<]*<)")
MODE_ALT = re.compile(r'alt="(Light mode|Dark mode)')
SECTION = re.compile(r"^(?=## )", re.M)
VERSION = re.compile(r"^## (\d+(?:\.\d+)*)")
# A list straight after a line of text: GitHub renders it, Python-Markdown wants a blank line.
LIST_AFTER_TEXT = re.compile(
    r"^((?![ \t]*(?:[-*+]|\d+\.)[ \t]).*\S.*)\n([-*+] |\d+\. )", re.M
)


def adapt(markdown: str, page: str = "index.md") -> str:
    """GitHub-flavoured Markdown, adapted for Zensical."""
    markdown = SCREENSHOT.sub(lambda m: clip(m, page), PICTURE.sub(picture, markdown))
    markdown = FIGURE.sub(phone_version, markdown)
    markdown = MODE_TEXT.sub(
        lambda m: (
            f'<span class="bf-day">{m[1]}</span>'
            f'<span class="bf-night">{OTHER_MODE[m[1]]}</span>'
        ),
        markdown,
    )
    markdown = SETTINGS.sub(settings_list, TABLE.sub(table_to_grid, markdown))
    return LIST_AFTER_TEXT.sub(r"\1\n\n\2", markdown)


def picture(match: re.Match) -> str:
    """A day/night pair as both shots, each tagged with its mode; the stylesheet picks which one
    each scheme shows, the header toggle included, and not only the system's. The <img> shot is
    the day one, as GitHub reads it: a pair written the other way round swaps the two. A figure
    is drawn on a transparent ground for its theme's page, so it is tagged to follow the page."""
    night, day, rest = match.groups()
    night_rest = MODE_ALT.sub(lambda m: f'alt="{OTHER_MODE[m[1]]}', rest)
    figure = " bf-figure" if "figures/" in day else ""
    return (
        f'<img src="{day}" class="bf-day{figure}"{rest}>'
        f'<img src="{night}" class="bf-night{figure}"{night_rest}>'
    )


def phone_version(match: re.Match) -> str:
    """A figure with a phone version beside it, shown as that one on a phone."""
    folder, name = match.groups()
    if not (REPO / "docs" / f"{name}_phone.svg").exists():
        return match.group(0)
    return (
        f'<picture><source media="(max-width: 30em)" srcset="{folder}{name}_phone.svg">'
        f"{match.group(0)}</picture>"
    )


def clip(match: re.Match, page: str) -> str:
    """A screenshot with a recorded clip beside it, as that clip in the Karoo frame.

    Zensical serves `hud.md` as `hud/index.html` and rewrites the video's `src` to match, but
    not its `poster`: the poster climbs the extra folder here."""
    folder, name, alt = match.groups()
    up = "" if page == "index.md" else "../"
    if not (REPO / "docs" / "screenshots" / f"{name}.mp4").exists():
        return match.group(0)
    mode = MODE.search(match.group(0))
    return (
        f'<span class="karoo{" " + mode.group(1) if mode else ""}"><video class="bf-clip" src="{folder}{name}.mp4"'
        f' poster="{up}{folder}{name}_poster.jpg" muted playsinline preload="metadata"'
        f' aria-label="{alt}"></video></span>'
    )


def settings_list(match: re.Match) -> str:
    """A Setting | Effect table as a list: each setting's name beside what it does."""
    rows = [
        (c.strip() for c in line.strip().strip("|").split("|"))
        for line in match.group(1).strip().splitlines()
    ]
    entries = [
        f'<div class="bf-setting-name">{setting}</div>\n'
        f'<div class="bf-setting-effect" markdown>\n{effect}\n</div>'
        for setting, effect in rows
    ]
    return '<div class="bf-settings" markdown>\n' + "\n".join(entries) + "\n</div>\n"


def table_to_grid(match: re.Match) -> str:
    """A GitHub table of captions over screenshots, as a grid of captioned figures."""
    rows = [CELL.findall(r) for r in ROW.findall(match.group(1))]
    if not any("<img" in c for r in rows for c in r):
        return match.group(0)
    if "<th" in match.group(1):
        return labelled_grid(match.group(1))
    figures = [
        f"<figure>{image.strip()}<figcaption>{caption.strip()}</figcaption></figure>"
        for captions, images in zip(rows[0::2], rows[1::2])
        for caption, image in zip(captions, images)
    ]
    return (
        f'<div class="shots shots-{len(rows[0])}">\n' + "\n".join(figures) + "\n</div>"
    )


def labelled_grid(table: str) -> str:
    """A table whose rows are named by a `<th>`, as a grid: short column labels over the
    screenshots, each row's name on its left. With more than one column, every row also carries
    the column labels again, for a phone, where its name goes above them."""
    rows = [LABELLED_CELL.findall(r) for r in ROW.findall(table)]
    kind = lambda tag, content: (
        "bf-row" if tag == "th" else "bf-shot" if "<img" in content else "bf-column"
    )
    cell = lambda name, content: f'<div class="{name}">{content.strip()}</div>'
    labels = [c for tag, c in rows[0] if kind(tag, c) == "bf-column"]
    again = [cell("bf-column bf-again", c) for c in labels] if len(labels) > 1 else []
    cells = []
    for number, row in enumerate(rows):
        name, *rest = [cell(kind(tag, content), content) for tag, content in row]
        cells += [name, *(again if number else []), *rest]
    return (
        f'<div class="bf-grid" style="--columns: {len(rows[0]) - 1}">\n'
        + "\n".join(cells)
        + "\n</div>"
    )


def fetch_json(url: str):
    """The JSON GitHub answers at url; None when GitHub is unreachable."""
    # With a token, as in the deploy workflow, the API's per-IP limit for anonymous calls does
    # not apply; shared CI runners can exhaust that limit.
    token = os.environ.get("GITHUB_TOKEN")
    headers = {"Authorization": f"Bearer {token}"} if token else {}
    try:
        request = urllib.request.Request(url, headers=headers)
        with urllib.request.urlopen(request, timeout=5) as response:
            return json.load(response)
    except OSError:
        return None


def fetch_tag(url: str) -> str:
    """The tag of the latest release at url; empty when GitHub is unreachable."""
    release = fetch_json(url)
    return release["tag_name"] if release else ""


@functools.cache
def release_dates() -> dict[str, str]:
    """Each published release's tag and the day it came out, as '4 Oct 2026'."""
    dates = {}
    for release in fetch_json(RELEASE_LIST) or []:
        day = datetime.date.fromisoformat(release["published_at"][:10])
        dates[release["tag_name"]] = f"{day.day} {day:%b %Y}"
    return dates


def dated(changelog: str) -> str:
    """Version headings carry their release day as data-date, which the CSS draws after the
    number; an attribute rather than text keeps the heading's anchor and the contents clean."""

    def date(match: re.Match) -> str:
        day = release_dates().get(match[2])
        return f'{match[1]} {{data-date="{day}"}}' if day else match[1]

    return re.sub(r"^(## (\d+(?:\.\d+)*).*)$", date, changelog, flags=re.M)


def pictured(changelog: str) -> str:
    """A link under each major version that has a page of pictures, `pages/whats-new-<major>.md`.
    Added here because the changelog is also shown on the Karoo, which renders no markdown."""

    def link(match: re.Match) -> str:
        page = f"whats-new-{match[2]}.md"
        if page not in whats_new():
            return match[0]
        return f"{match[0]}\n\n[The main changes in pictures]({page})"

    return re.sub(r"^(## (\d+)\.0\b.*)$", link, changelog, flags=re.M)


@functools.cache
def latest_release() -> str:
    """The stable release the download button points at."""
    return fetch_tag(RELEASES)


@functools.cache
def latest_beta() -> str:
    """The Betafish release, only when it is ahead of stable. BETA_RELEASE overrides it, to preview."""
    beta = os.environ.get("BETA_RELEASE") or fetch_tag(BETA_RELEASES)
    stable = latest_release()
    if not beta or not stable or version_key(beta) <= version_key(stable):
        return ""
    return beta


def whats_new() -> list[str]:
    """The What's new pages of the versions that are out, stable or beta, newest first. All of
    them when the release is unknown, as in split_changelog."""
    newest = latest_beta() or latest_release()
    majors = sorted(
        (
            int(page.stem.rsplit("-", 1)[1])
            for page in SITE.glob("pages/whats-new-*.md")
        ),
        reverse=True,
    )
    return [
        f"whats-new-{major}.md"
        for major in majors
        if not newest or major <= version_key(newest)[0]
    ]


def write_config() -> None:
    """Drop the menu entries of What's new pages that are not out: they would be dead links."""
    lines = (SITE / "zensical.source.toml").read_text().splitlines(keepends=True)
    pages = whats_new()
    config = "".join(
        line
        for line in lines
        if not (entry := re.search(r"whats-new-\d+\.md", line)) or entry[0] in pages
    )
    # A running `zensical serve` quits when its config is written, so leave an unchanged one alone.
    if not CONFIG.exists() or CONFIG.read_text() != config:
        CONFIG.write_text(config)


def version_key(version: str) -> tuple[int, ...]:
    """5.0.0-beta1 and 5.0 both as (5, 0, 0): the beta suffix and trailing zeros do not count."""
    parts = [int(part) for part in version.split("-")[0].split(".")]
    return tuple(parts + [0] * (3 - len(parts)))


def split_changelog(changelog: str, release: str, beta: str) -> tuple[str, str]:
    """The released part of the changelog, and the sections only the beta carries.

    All of it counts as released when the release is unknown.
    """
    if not release:
        return changelog, ""
    head, *sections = SECTION.split(changelog)
    released, coming = [head], []
    for section in sections:
        match = VERSION.match(section)
        if not match or version_key(match[1]) <= version_key(release):
            released.append(section)
        elif beta and version_key(match[1]) <= version_key(beta):
            coming.append(section)
    return "".join(released), "".join(coming)


def betafish(text: str) -> str:
    """A line marked with the beta fish."""
    return f'<p class="bf-beta"><img src="../betafish.png" alt=""><span>{text}</span></p>\n'


def changelog_page(released: str, coming: str) -> str:
    """The released history, opening with a pointer to what is coming while a beta is ahead."""
    if not coming:
        return released
    title, _, rest = released.partition("\n")
    version = VERSION.match(coming)[1]
    pointer = betafish(f'{version} is in beta. <a href="../coming/">What\'s coming</a>')
    return f"{title}\n\n{pointer}{rest}"


def coming_page(coming: str, beta: str) -> str:
    intro = betafish(
        f'These changes are in <a href="{BETA_APK}">Betafish {beta}</a>, the beta of the '
        "next release. It installs over Barberfish the same way and keeps your settings. "
        "Betas are less tested, so expect rough edges."
    )
    return f"# What's coming\n\n{intro}\n{coming}"


def home(coming: str) -> str:
    """The home page: the hero, then home.md."""
    beta = latest_beta()
    link = ', with <a href="coming/">what\'s coming</a>' if coming else ""
    beta_line = (
        f'<p class="bf-hero-beta">or try <a href="{BETA_APK}">Betafish {beta}</a>{link}</p>'
        if beta
        else ""
    )
    hero = (
        (SITE / "hero.html")
        .read_text()
        .replace("{version}", latest_release())
        .replace("{beta}", beta_line)
    )
    pages = whats_new()
    news = (
        f"[What's new in {re.search(r'[0-9]+', pages[0])[0]}.0]({pages[0]}) "
        "shows the latest changes in pictures. "
        if pages
        else ""
    )
    body = (SITE / "home.md").read_text().replace("{whats_new}", news)
    return "---\nhide: [navigation, toc]\n---\n\n" + hero + "\n" + adapt(body)


def beta_aside(beta: str, coming: str) -> str:
    if not beta:
        return ""
    link = "    [What it brings](../coming.md).\n" if coming else ""
    return (
        '!!! tip "Want new features early?"\n'
        f"    [Betafish {beta}]({BETA_APK}) is the beta of the next release. It installs over\n"
        "    Barberfish the same way, keeps your settings, and updates itself in the Karoo's\n"
        "    extension manager. Betas are less tested, so expect rough edges.\n"
        f"{link}"
    )


def beta_now(beta: str) -> str:
    """The Betafish line on the feedback page, while a beta is ahead of stable."""
    if not beta:
        return ""
    return betafish(
        f'Betafish {beta} is out now. <a href="../coming/">What\'s coming</a>'
    )


def paint(color: str, prefix: str) -> str:
    """An Android #RRGGBB or #AARRGGBB colour as currentColor with its alpha."""
    alpha = int(color[1:3], 16) / 255 if len(color) == 9 else 1
    if alpha == 0:
        return f' {prefix}="none"'
    opacity = f' {prefix}-opacity="{alpha:.2f}"' if alpha < 1 else ""
    return f' {prefix}="currentColor"{opacity}'


def vector_to_svg(element: ElementTree.Element) -> str:
    """An Android vector drawable's groups and paths as SVG, painted in currentColor."""
    attribute = lambda name, default=None: element.get(ANDROID + name, default)
    inner = "".join(vector_to_svg(child) for child in element)
    match element.tag:
        case "vector":
            box = f"0 0 {attribute('viewportWidth')} {attribute('viewportHeight')}"
            return (
                f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{box}">{inner}</svg>'
            )
        case "group":
            shift = f"{attribute('translateX', '0')} {attribute('translateY', '0')}"
            return f'<g transform="translate({shift})">{inner}</g>'
        case "path":
            stroke = attribute("strokeColor")
            strokes = (
                paint(stroke, "stroke")
                + f' stroke-width="{attribute("strokeWidth", "1")}"'
                if stroke
                else ""
            )
            fill = paint(attribute("fillColor", "#000000"), "fill")
            return f'<path d="{attribute("pathData")}"{fill}{strokes}/>'
    return inner


def write_app_icons() -> None:
    ICONS.mkdir(parents=True, exist_ok=True)
    for name in APP_ICONS:
        drawable = ElementTree.parse(DRAWABLES / f"ic_{name}.xml").getroot()
        (ICONS / f"{name.replace('_', '-')}.svg").write_text(vector_to_svg(drawable))


def main() -> None:
    # Without the release the changelog would show unreleased sections as released; in CI, fail
    # and keep the published site rather than deploy that.
    if os.environ.get("CI") and not latest_release():
        raise SystemExit("prepare.py: could not read the latest release from GitHub")
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    for name in IMAGES:
        shutil.copytree(REPO / "docs" / name, OUT / name)
    released, coming = split_changelog(
        (REPO / "CHANGELOG.md").read_text(), latest_release(), latest_beta()
    )
    (OUT / "index.md").write_text(home(coming))
    (OUT / "changelog.md").write_text(
        adapt(changelog_page(pictured(dated(released)), coming), "changelog.md")
    )
    if coming:
        (OUT / "coming.md").write_text(
            adapt(coming_page(pictured(coming), latest_beta()), "coming.md")
        )
    write_config()
    for src in (SITE / "pages").rglob("*.md"):
        if src.name.startswith("whats-new-") and src.name not in whats_new():
            continue
        page = (
            src.read_text()
            .replace("{beta}", beta_aside(latest_beta(), coming))
            .replace("{beta_now}", beta_now(latest_beta() if coming else ""))
        )
        (OUT / src.relative_to(SITE / "pages")).parent.mkdir(
            parents=True, exist_ok=True
        )
        (OUT / src.relative_to(SITE / "pages")).write_text(adapt(page, src.name))
    shutil.copytree(SITE / "theme", OUT, dirs_exist_ok=True)
    write_app_icons()
    shutil.copy(
        REPO / "app/src/stable/res/drawable-xxhdpi/ic_logo_bar.png", OUT / "logo.png"
    )
    shutil.copy(
        REPO / "app/src/beta/res/drawable-xxhdpi/ic_logo_bar.png", OUT / "betafish.png"
    )


if __name__ == "__main__":
    main()

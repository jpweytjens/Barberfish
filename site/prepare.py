"""Assemble the site's docs folder from the repo's Markdown, adapting the GitHub-only layout."""

import json
import re
import shutil
import urllib.request
from pathlib import Path

SITE = Path(__file__).parent
REPO = SITE.parent
OUT = SITE / "build" / "docs"
RELEASES = "https://api.github.com/repos/jpweytjens/barberfish/releases/latest"
SKIP = {"superpowers", "architecture.md", "sdk-findings.md", "README.md"}

TABLE = re.compile(r"<table>(.*?)</table>", re.S)
ROW = re.compile(r"<tr>(.*?)</tr>", re.S)
CELL = re.compile(r"<td[^>]*>(.*?)</td>", re.S)
# A list straight after a line of text: GitHub renders it, Python-Markdown wants a blank line.
LIST_AFTER_TEXT = re.compile(
    r"^((?![ \t]*(?:[-*+]|\d+\.)[ \t]).*\S.*)\n([-*+] |\d+\. )", re.M
)


def adapt(markdown: str) -> str:
    """GitHub-flavoured Markdown, adapted for Zensical."""
    return LIST_AFTER_TEXT.sub(r"\1\n\n\2", TABLE.sub(table_to_grid, markdown))


def table_to_grid(match: re.Match) -> str:
    """A GitHub table of captions over screenshots, as a grid of captioned figures."""
    rows = [CELL.findall(r) for r in ROW.findall(match.group(1))]
    if not any("<img" in c for r in rows for c in r):
        return match.group(0)
    figures = [
        f"<figure>{image.strip()}<figcaption>{caption.strip()}</figcaption></figure>"
        for captions, images in zip(rows[0::2], rows[1::2])
        for caption, image in zip(captions, images)
    ]
    return (
        f'<div class="shots shots-{len(rows[0])}">\n' + "\n".join(figures) + "\n</div>"
    )


def latest_release() -> str:
    """The tag of the release the download button points at; empty when GitHub is unreachable."""
    try:
        with urllib.request.urlopen(RELEASES, timeout=5) as response:
            return json.load(response)["tag_name"]
    except OSError:
        return ""


def home(readme: str) -> str:
    body = readme.split("## Highlights", 1)[1].split("## Credits", 1)[0]
    body = body.replace("docs/", "").replace("(README.md)", "(how-to/index.md)")
    body = re.sub(
        r"\]\(app/[^)]*\)", "](https://github.com/jpweytjens/barberfish)", body
    )
    hero = (SITE / "hero.html").read_text().replace("{version}", latest_release())
    return (
        "---\nhide: [navigation, toc]\n---\n\n" + hero + "\n## Highlights" + adapt(body)
    )


def main() -> None:
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    for src in (REPO / "docs").iterdir():
        if src.name in SKIP:
            continue
        if src.is_dir():
            shutil.copytree(src, OUT / src.name)
        elif src.suffix == ".md":
            (OUT / src.name).write_text(adapt(src.read_text()))
    (OUT / "index.md").write_text(home((REPO / "README.md").read_text()))
    (OUT / "changelog.md").write_text(adapt((REPO / "CHANGELOG.md").read_text()))
    shutil.copytree(SITE / "pages", OUT, dirs_exist_ok=True)
    shutil.copytree(SITE / "theme", OUT, dirs_exist_ok=True)
    shutil.copy(
        REPO / "app/src/stable/res/drawable-xxhdpi/ic_logo_bar.png", OUT / "logo.png"
    )


if __name__ == "__main__":
    main()

"""Build the site as it looks around a release, and check that every page it links to exists."""

import importlib.util
import re
import shutil
import subprocess
from pathlib import Path
from urllib.parse import unquote, urljoin, urlsplit

import pytest

SITE = Path(__file__).parent
REPO = SITE.parent
CHANGELOG = "# Changelog\n\n## 5.0\n\n- New\n\n## 4.0\n\n- Old\n"
LINK = re.compile(r'<a\b[^>]*?\bhref="([^"]+)"')


def build(repo: Path, beta: str, monkeypatch: pytest.MonkeyPatch) -> Path:
    """The site built in a copy of the repo, with 4.0 as the stable release.

    Zensical gets no config by name, so this reads the same one as a bare `zensical serve`.
    """
    site = repo / "site"
    shutil.copytree(
        SITE,
        site,
        ignore=shutil.ignore_patterns("build", "__pycache__", "zensical.toml"),
    )
    for name in ("docs", "app"):
        (repo / name).symlink_to(REPO / name)
    (repo / "CHANGELOG.md").write_text(CHANGELOG)

    spec = importlib.util.spec_from_file_location("prepare", site / "prepare.py")
    prepare = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(prepare)
    releases = {
        prepare.RELEASES: {"tag_name": "4.0"},
        prepare.BETA_RELEASES: {"tag_name": beta},
    }
    monkeypatch.delenv("BETA_RELEASE", raising=False)
    monkeypatch.setattr(prepare, "fetch_json", releases.get)
    prepare.main()
    subprocess.run(["zensical", "build"], cwd=site, check=True)
    return site / "build" / "site"


def dead_links(built: Path) -> set[tuple[str, str]]:
    """Each page with a link to a page or file the build does not have, resolved as a browser does."""
    dead = set()
    for page in built.rglob("*.html"):
        address = f"/{page.relative_to(built)}"
        for href in LINK.findall(page.read_text()):
            url = urlsplit(href)
            if url.scheme or url.netloc or not url.path:
                continue
            target = built / unquote(urljoin(address, url.path)).lstrip("/")
            if not (target / "index.html" if target.is_dir() else target).is_file():
                dead.add((str(page.relative_to(built)), href))
    return dead


@pytest.mark.parametrize(
    ("beta", "whats_new", "coming"),
    [
        pytest.param("4.0.0-beta5", False, False, id="no beta ahead of stable"),
        pytest.param("5.0.0-beta1", True, True, id="5.0 in beta"),
        pytest.param("4.5.0-beta1", False, False, id="beta not in the changelog"),
    ],
)
def test_links_follow_the_releases(tmp_path, monkeypatch, beta, whats_new, coming):
    built = build(tmp_path, beta, monkeypatch)

    assert (built / "whats-new-5").exists() == whats_new
    assert (built / "coming").exists() == coming
    assert list(built.rglob("*.html"))
    assert dead_links(built) == set()

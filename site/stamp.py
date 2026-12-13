"""Stamp the site's own CSS and JS links with a hash of their content, after zensical build.

A browser that cached theme.css would otherwise pair new pages with the old stylesheet; a new
hash is a new address, so a change is always fetched.
"""

import hashlib
from pathlib import Path

SITE = Path(__file__).parent / "build" / "site"
ASSETS = [*SITE.glob("stylesheets/*.css"), *SITE.glob("javascripts/*.js")]

stamps = {
    str(path.relative_to(SITE)): hashlib.sha256(path.read_bytes()).hexdigest()[:8]
    for path in ASSETS
}
for page in SITE.rglob("*.html"):
    html = page.read_text()
    for asset, stamp in stamps.items():
        html = html.replace(f'{asset}"', f'{asset}?v={stamp}"')
    page.write_text(html)
print(f"stamped {len(stamps)} assets")

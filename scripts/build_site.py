#!/usr/bin/env python3
"""Build the static CubicWorldGen documentation site from Markdown sources."""

from __future__ import annotations

import hashlib
import html
import json
import re
import shutil
from pathlib import Path

import markdown

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "src"
CONTENT = SRC / "content"
SRC_ASSETS = SRC / "assets"
ASSETS = ROOT / "assets"
GENERATED_HTML_COMMENT = (
    "<!-- GENERATED FILE: do not edit directly. "
    "Edit src/content/ and run scripts/build_site.py. -->"
)

SITE_TITLE = "CubicWorldGen Documentation"
SITE_TAGLINE = "CustomCubic preset format reference"
REPO_URL = "https://github.com/OpenCubicChunks/CubicWorldGen"
WIKI_URL = "https://github.com/OpenCubicChunks/CubicWorldGen/wiki"

NAV = [
    (
        "Overview",
        [
            {"slug": "Home", "label": "Home"},
            {"slug": "Preset-Format", "label": "Preset format overview"},
        ],
    ),
    (
        "Format versions",
        [
            {"slug": "pre-v0", "label": "Pre-V0"},
            {
                "label": "V0",
                "children": [
                    {"slug": "v0-advanced-ore-config", "label": "Advanced ore config"},
                    {"slug": "v0-cube-areas", "label": "Cube areas"},
                    {"slug": "v0-replacer-config", "label": "Replacer config"},
                ],
            },
            {"slug": "v1", "label": "V1"},
            {"slug": "v2", "label": "V2"},
            {"slug": "v2.5", "label": "V2.5"},
            {"slug": "v3", "label": "V3"},
            {"slug": "v4", "label": "V4"},
            {"slug": "v5", "label": "V5"},
            {"slug": "v6", "label": "V6"},
            {"slug": "v7", "label": "V7"},
            {"slug": "v8", "label": "V8"},
            {"slug": "v9", "label": "V9 (current)"},
        ],
    ),
    (
        "Shared documentation",
        [
            {"slug": "json-and-presets", "label": "JSON syntax, storage and fixers"},
            {"slug": "blocks-and-biomes", "label": "Block states, blocks, biomes and filters"},
            {"slug": "terrain-and-structures", "label": "World and structure options"},
            {"slug": "terrain-shape", "label": "Terrain shape and noise"},
            {"slug": "ores", "label": "Ores"},
            {"slug": "user-functions", "label": "User functions"},
            {"slug": "lakes", "label": "Lakes"},
            {"slug": "generation-conditions", "label": "Generation conditions"},
            {"slug": "caves", "label": "Caves"},
            {"slug": "replacers", "label": "Replacers (V7+)"},
            {"slug": "legacy-replacer-config", "label": "Legacy replacer config (V0.3–V6)"},
            {"slug": "cube-areas", "label": "Cube areas / layers"},
        ],
    ),
]


def page_file(slug: str) -> str:
    return "index.html" if slug.lower() == "home" else f"{slug.lower()}.html"


def page_url(slug: str) -> str:
    return page_file(slug)


def collect_sources() -> dict[str, Path]:
    sources: dict[str, Path] = {}
    for path in sorted(CONTENT.rglob("*.md")):
        sources[path.stem.lower()] = path
    return sources


def compute_build_id() -> str:
    """Short content hash used to bust browser/CDN caches for assets and search index."""
    digest = hashlib.sha256()
    for base in (CONTENT, SRC_ASSETS):
        for path in sorted(base.rglob("*")):
            if path.is_file():
                digest.update(path.relative_to(ROOT).as_posix().encode("utf-8"))
                digest.update(b"\0")
                digest.update(path.read_bytes())
    digest.update(Path(__file__).read_bytes())
    return digest.hexdigest()[:10]


def copy_source_assets() -> None:
    """Copy manually maintained assets from src/assets into the generated assets folder."""
    for src in sorted(SRC_ASSETS.rglob("*")):
        if not src.is_file():
            continue
        rel = src.relative_to(SRC_ASSETS)
        dest = ASSETS / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        if src.suffix in {".css", ".js", ".svg"}:
            text = src.read_text(encoding="utf-8")
            banner = (
                f"GENERATED FILE — source: src/assets/{rel.as_posix()}. "
                "Rebuild with scripts/build_site.py."
            )
            if src.suffix == ".css":
                dest.write_text(f"/* {banner} */\n{text}", encoding="utf-8")
            elif src.suffix == ".js":
                dest.write_text(f"/* {banner} */\n{text}", encoding="utf-8")
            else:
                dest.write_text(f"<!-- {banner} -->\n{text}", encoding="utf-8")
        else:
            shutil.copy2(src, dest)


def nav_items():
    for group, entries in NAV:
        for entry in entries:
            yield group, entry
            for child in entry.get("children", []):
                yield group, child


def strip_markdown(text: str) -> str:
    text = re.sub(r"```.*?```", " ", text, flags=re.S)
    text = re.sub(r"`([^`]*)`", r"\1", text)
    text = re.sub(r"!\[([^\]]*)\]\([^)]*\)", r"\1", text)
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
    text = re.sub(r"^[#>*+\-\s\d.]+", " ", text, flags=re.M)
    text = re.sub(r"[*_~|]", " ", text)
    return re.sub(r"\s+", " ", text).strip()


def extract_title(md_text: str, fallback: str) -> str:
    match = re.search(r"^#\s+(.+?)\s*$", md_text, flags=re.M)
    return match.group(1).strip() if match else fallback


def extract_description(md_text: str) -> str:
    for block in re.split(r"\n\s*\n", md_text):
        block = block.strip()
        if not block or block.startswith(("#", "|", "```", "-", "*", ">", "1.")):
            continue
        plain = strip_markdown(block)
        if plain:
            return plain[:180]
    return SITE_TAGLINE


def render_nav(active_slug: str) -> str:
    parts = []
    for group, entries in NAV:
        parts.append(f'<div class="nav-group" data-nav-group>')
        parts.append(f'<div class="nav-group-title">{html.escape(group)}</div>')
        parts.append('<ul class="nav-list">')
        for entry in entries:
            if "children" in entry:
                parts.append('<li class="nav-subgroup">')
                parts.append(f'<div class="nav-subtitle">{html.escape(entry["label"])}</div>')
                parts.append('<ul class="nav-sublist">')
                for child in entry["children"]:
                    parts.append(render_nav_item(child, active_slug))
                parts.append('</ul></li>')
            else:
                parts.append(render_nav_item(entry, active_slug))
        parts.append('</ul></div>')
    return "\n".join(parts)


def render_nav_item(entry: dict, active_slug: str) -> str:
    active = entry["slug"].lower() == active_slug.lower()
    cls = "nav-link active" if active else "nav-link"
    current = ' aria-current="page"' if active else ""
    url = page_url(entry["slug"])
    return (
        f'<li><a class="{cls}" href="{url}" data-title="{html.escape(entry["label"])}"{current}>'
        f'{html.escape(entry["label"])}</a></li>'
    )


def render_toc(tokens: list) -> str:
    if not tokens:
        return ""
    def render_list(items, depth=0):
        out = [f'<ul class="toc-list depth-{depth}">']
        for item in items:
            if depth > 1:
                continue
            out.append('<li>')
            out.append(f'<a href="#{html.escape(item["id"])}">{item["name"]}</a>')
            if item.get("children") and depth < 1:
                out.append(render_list(item["children"], depth + 1))
            out.append('</li>')
        out.append('</ul>')
        return "".join(out)
    return render_list(tokens, 0)


def render_page_contents(tokens: list) -> str:
    """Build a Wikipedia-style in-page contents box from the page headings."""
    if not tokens:
        return ""
    items = []
    for item in tokens:
        children = []
        for child in item.get("children", []) or []:
            children.append(
                f'<li><a href="#{html.escape(child["id"])}">{html.escape(child["name"])}</a></li>'
            )
        sublist = f'<ol>{"".join(children)}</ol>' if children else ""
        items.append(
            f'<li><a href="#{html.escape(item["id"])}">{html.escape(item["name"])}</a>{sublist}</li>'
        )
    return (
        '<details class="page-contents" open>'
        '<summary>Contents</summary>'
        '<nav aria-label="Table of contents">'
        f'<ol class="page-contents-list">{"".join(items)}</ol>'
        '</nav>'
        '</details>'
    )


def template(
    *,
    title: str,
    description: str,
    body: str,
    active_slug: str = "",
    breadcrumb_group: str = "",
    toc_html: str = "",
    page_class: str = "",
    canonical: str = "",
    build_id: str = "",
) -> str:
    page_title = SITE_TITLE if title == SITE_TITLE else f"{title} · {SITE_TITLE}"
    breadcrumb = ['<a href="index.html">Home</a>']
    if breadcrumb_group and active_slug.lower() != "home":
        breadcrumb.append(f"<span>{html.escape(breadcrumb_group)}</span>")
    if active_slug.lower() != "home" and title != SITE_TITLE:
        breadcrumb.append(f"<span>{html.escape(title)}</span>")
    crumb_html = " <span class=\"crumb-sep\">/</span> ".join(breadcrumb)
    toc_block = ""
    if toc_html:
        toc_block = f'''<aside class="toc" aria-label="On this page">
  <div class="toc-title">On this page</div>
  {toc_html}
</aside>'''
    return f'''{GENERATED_HTML_COMMENT}
<!doctype html>
<html lang="en" data-theme="light">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="description" content="{html.escape(description, quote=True)}">
  <meta name="theme-color" content="#2b6cb0">
  <title>{html.escape(page_title)}</title>
  <link rel="icon" href="assets/img/favicon.svg?v={build_id}" type="image/svg+xml">
  <script>
    (() => {{
      try {{
        const saved = localStorage.getItem("cwg-docs-theme");
        if (saved === "dark" || saved === "light") document.documentElement.dataset.theme = saved;
        else if (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches) document.documentElement.dataset.theme = "dark";
      }} catch (e) {{}}
    }})();
  </script>
  <link rel="stylesheet" href="assets/css/style.css?v={build_id}">
</head>
<body class="{page_class}">
  <a class="skip-link" href="#main-content">Skip to content</a>
  <header class="site-header">
    <button class="icon-button nav-toggle" id="nav-toggle" type="button" aria-label="Open navigation" aria-controls="sidebar" aria-expanded="false">
      <span></span><span></span><span></span>
    </button>
    <a class="brand" href="index.html">
      <span class="brand-mark" aria-hidden="true">◈</span>
      <span class="brand-text"><strong>CubicWorldGen</strong><small>Documentation</small></span>
    </a>
    <div class="header-actions">
      <a class="header-link" href="search.html" aria-label="Search documentation" title="Search documentation">
        <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path fill="currentColor" d="M9.5 3a6.5 6.5 0 1 0 3.96 11.66l4.44 4.44 1.41-1.41-4.44-4.44A6.5 6.5 0 0 0 9.5 3Zm0 2a4.5 4.5 0 1 1 0 9 4.5 4.5 0 0 1 0-9Z"/></svg>
        <span class="header-link-text">Search</span>
      </a>
      <button class="icon-button theme-toggle" id="theme-toggle" type="button" aria-label="Switch to dark theme" title="Toggle color theme">
        <svg class="icon-sun" viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path fill="currentColor" d="M12 17a5 5 0 1 0 0-10 5 5 0 0 0 0 10Zm0-13a1 1 0 0 1 1 1v1a1 1 0 1 1-2 0V5a1 1 0 0 1 1-1Zm0 14a1 1 0 0 1 1 1v1a1 1 0 1 1-2 0v-1a1 1 0 0 1 1-1Zm8-6a1 1 0 0 1-1 1h-1a1 1 0 1 1 0-2h1a1 1 0 0 1 1 1ZM6 12a1 1 0 0 1-1 1H4a1 1 0 1 1 0-2h1a1 1 0 0 1 1 1Zm12.02-5.61a1 1 0 0 1 0 1.41l-.7.71a1 1 0 1 1-1.42-1.42l.71-.7a1 1 0 0 1 1.41 0ZM7.1 16.9a1 1 0 0 1 0 1.41l-.71.71a1 1 0 0 1-1.41-1.42l.7-.7a1 1 0 0 1 1.42 0Zm11.32.71a1 1 0 0 1-1.41 1.41l-.71-.7a1 1 0 0 1 1.42-1.42l.7.71ZM7.1 7.1a1 1 0 0 1-1.42 0l-.7-.71a1 1 0 0 1 1.41-1.41l.71.7a1 1 0 0 1 0 1.42Z"/></svg>
        <svg class="icon-moon" viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path fill="currentColor" d="M20.35 14.5A8.5 8.5 0 0 1 9.5 3.65a8.5 8.5 0 1 0 10.85 10.85Z"/></svg>
      </button>
    </div>
  </header>

  <div class="layout">
    <aside class="sidebar" id="sidebar">
      <div class="sidebar-search">
        <label class="sr-only" for="nav-filter">Filter navigation</label>
        <input id="nav-filter" type="search" placeholder="Filter navigation…" autocomplete="off">
      </div>
      <nav class="sidebar-nav" aria-label="Documentation navigation">
        {render_nav(active_slug)}
      </nav>
      <div class="sidebar-footer">
        <a href="{REPO_URL}" target="_blank" rel="noopener">GitHub repository ↗</a>
        <a href="{WIKI_URL}" target="_blank" rel="noopener">Legacy wiki ↗</a>
      </div>
    </aside>
    <div class="sidebar-backdrop" id="sidebar-backdrop"></div>

    <main class="main" id="main-content">
      <div class="main-inner">
        <div class="content-column">
          <nav class="breadcrumbs" aria-label="Breadcrumb">{crumb_html}</nav>
          <article class="markdown-body">
{body}
          </article>
          <footer class="page-footer">
            <span>CubicWorldGen Configuration Documentation</span>
            <a href="#main-content">Back to top ↑</a>
          </footer>
        </div>
        {toc_block}
      </div>
    </main>
  </div>
  <script src="assets/js/site.js?v={build_id}" defer></script>
</body>
</html>
'''


def build() -> None:
    sources = collect_sources()
    build_id = compute_build_id()
    slug_map = {key: page_file(key) for key in sources}

    titles: dict[str, str] = {}
    descriptions: dict[str, str] = {}
    group_for: dict[str, str] = {}
    label_for: dict[str, str] = {}
    for group, entry in nav_items():
        if "slug" not in entry:
            continue
        slug = entry["slug"]
        label_for[slug.lower()] = entry["label"]
        group_for[slug.lower()] = group

    # Remove generated output from previous builds, but keep sources and metadata.
    for old in ROOT.glob("*.html"):
        old.unlink()
    shutil.rmtree(ASSETS, ignore_errors=True)
    ASSETS.mkdir(parents=True, exist_ok=True)
    copy_source_assets()

    search_entries = []

    for key, source_path in sources.items():
        md_text = source_path.read_text(encoding="utf-8")
        title = extract_title(md_text, label_for.get(key, source_path.stem))
        description = extract_description(md_text)
        titles[key] = title
        descriptions[key] = description

        md = markdown.Markdown(
            extensions=["extra", "toc", "sane_lists", "smarty"],
            extension_configs={"toc": {"permalink": False, "toc_depth": "2-4"}},
            output_format="html5",
        )
        body = md.convert(md_text)
        toc_tokens = md.toc_tokens

        # Keep long code examples out of the way until the reader expands them.
        def wrap_code_block(match: re.Match) -> str:
            block = match.group(0)
            if len(block) < 700:
                return block
            line_count = max(1, block.count("\n") - 1)
            is_json = 'class="language-json"' in block
            if is_json and line_count > 60:
                label = f"Show full JSON preset ({line_count} lines)"
            elif is_json:
                label = f"Show JSON example ({line_count} lines)"
            elif line_count > 1:
                label = f"Show code example ({line_count} lines)"
            else:
                label = "Show code example"
            return (
                '<details class="code-details">'
                f'<summary>{label}</summary>\n'
                f'{block}\n'
                '</details>'
            )

        body = re.sub(r"<pre>.*?</pre>", wrap_code_block, body, flags=re.S)

        # Wrap tables in a scrollable region and mark them for styling.
        body = re.sub(
            r"<table>(.*?)</table>",
            r'<div class="table-scroll" tabindex="0" role="region" aria-label="Scrollable table"><table>\1</table></div>',
            body,
            flags=re.S,
        )

        # Rewrite internal wiki-style links to generated .html pages.
        def rewrite_href(match: re.Match) -> str:
            quote = match.group(1)
            href = match.group(2)
            if href.startswith(("http://", "https://", "mailto:", "#", "/", "data:")):
                return match.group(0)
            target, sep, anchor = href.partition("#")
            target = target.rsplit("/", 1)[-1]
            if target.lower().endswith(".md"):
                target = target[:-3]
            key_target = target.lower()
            if key_target in slug_map:
                new_href = f"{slug_map[key_target]}{sep}{anchor}"
                return f'href={quote}{new_href}{quote}'
            return match.group(0)

        body = re.sub(r'href=(["\'])([^"\']+)\1', rewrite_href, body)

        page_contents = render_page_contents(toc_tokens)
        if page_contents:
            heading_end = body.find("</h1>")
            if heading_end != -1:
                heading_end += len("</h1>")
                first_para_end = body.find("</p>", heading_end)
                first_h2 = body.find("<h2", heading_end)
                if first_para_end != -1 and (first_h2 == -1 or first_para_end < first_h2):
                    insert_at = first_para_end + len("</p>")
                else:
                    insert_at = heading_end
                body = body[:insert_at] + "\n" + page_contents + body[insert_at:]

        active_slug = "Home" if key == "home" else source_path.stem
        page_title = "Home" if key == "home" else title
        toc_html = render_toc(toc_tokens) if key != "home" else ""
        out = template(
            title=page_title,
            description=description,
            body=body,
            active_slug=active_slug,
            breadcrumb_group=group_for.get(key, ""),
            toc_html=toc_html,
            page_class="page-home" if key == "home" else "page-doc",
            build_id=build_id,
        )
        (ROOT / page_file(key)).write_text(out, encoding="utf-8")

        plain_text = strip_markdown(md_text)
        headings = []
        for token in toc_tokens:
            headings.append(token["name"])
            for child in token.get("children", []):
                headings.append(child["name"])
        search_entries.append(
            {
                "title": page_title,
                "label": label_for.get(key, page_title),
                "url": page_url(key),
                "group": group_for.get(key, ""),
                "headings": headings,
                "text": plain_text,
            }
        )

    # Search page.
    search_body = '''<h1>Search documentation</h1>
<p class="search-intro">Search across all preset format versions and shared documentation pages.</p>
<div class="search-box">
  <label class="sr-only" for="search-input">Search documentation</label>
  <input id="search-input" type="search" placeholder="Search for an option, version or concept…" autocomplete="off">
</div>
<p class="search-status" id="search-status" aria-live="polite"></p>
<div class="search-results" id="search-results"></div>'''
    search_html = template(
        title="Search",
        description="Search the CubicWorldGen documentation.",
        body=search_body,
        active_slug="",
        breadcrumb_group="",
        page_class="page-search",
        build_id=build_id,
    )
    search_html = search_html.replace(
        f'<script src="assets/js/site.js?v={build_id}" defer></script>',
        f'<script src="assets/js/search-index.js?v={build_id}" defer></script>\n  <script src="assets/js/site.js?v={build_id}" defer></script>',
    )
    (ROOT / "search.html").write_text(search_html, encoding="utf-8")

    (ASSETS / "js" / "search-index.js").write_text(
        "/* GENERATED FILE — generated by scripts/build_site.py */\n"
        "window.CWG_SEARCH_INDEX = " + json.dumps(search_entries, ensure_ascii=False) + ";\n",
        encoding="utf-8",
    )

    # 404 page.
    not_found_body = f'''<h1>Page not found</h1>
<p>The page you requested does not exist in the CubicWorldGen documentation.</p>
<p><a class="button" href="index.html">Go to the documentation home</a></p>
<p>You can also try the <a href="search.html">search page</a>.</p>'''
    not_found = template(
        title="Page not found",
        description="Page not found in the CubicWorldGen documentation.",
        body=not_found_body,
        page_class="page-error",
        build_id=build_id,
    )
    (ROOT / "404.html").write_text(not_found, encoding="utf-8")

    print(f"Built {len(sources)} content pages, search index and 404 page into {ROOT}")


if __name__ == "__main__":
    build()

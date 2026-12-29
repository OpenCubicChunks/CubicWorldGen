# CubicWorldGen Documentation

Static documentation site for the **CustomCubic** preset format used by Cubic World Generation (CWG) for Minecraft 1.12.2.

The site is published with GitHub Pages at:

**https://opencubicchunks.github.io/CubicWorldGen/**

## Repository layout

- `index.html`, `*.html` — generated static pages ready to serve with GitHub Pages (no Jekyll required; `.nojekyll` is included).
- `assets/` — custom CSS, JavaScript (theme toggle, navigation, copy buttons, search, TOC scrollspy) and icons.
- `content/` — Markdown sources for all documentation pages.
- `scripts/build_site.py` — build script that converts `content/` into the static HTML pages, search index and 404 page.

## Building locally

Requires Python 3.9+ and the `Markdown` package:

```bash
python3 -m pip install -r requirements.txt
python3 scripts/build_site.py
```

Then open `index.html` directly in a browser or serve the directory:

```bash
python3 -m http.server 8000
```

## Publishing

This repository is intended to be pushed to the project's `gh-pages` branch:

```bash
git push -u origin gh-pages
```

GitHub Pages serves the generated HTML directly; no server-side build is needed. In the repository settings, select the `gh-pages` branch (root) as the Pages source if it is not enabled automatically.

## Editing docs

Edit the Markdown files in `content/`, then run `python3 scripts/build_site.py` to regenerate the HTML pages and `assets/js/search-index.js`. Internal links can use the same wiki-style slugs as the source documentation (for example `[ores](ores)` or `[V9](v9)`); the build script rewrites them to the generated `.html` pages.

## License

The documentation is part of the CubicWorldGen project; see the main repository for project licensing details.

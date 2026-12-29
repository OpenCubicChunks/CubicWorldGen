# CubicWorldGen Documentation

Static documentation site for the **CustomCubic** preset format used by Cubic World Generation (CWG) for Minecraft 1.12.2.

The site is published with GitHub Pages at:

**https://opencubicchunks.github.io/CubicWorldGen/**

## Repository layout

### Manually maintained sources

- `src/content/` — Markdown sources for all documentation pages.
- `src/assets/` — custom CSS, JavaScript (theme toggle, navigation, copy buttons, search, TOC scrollspy) and icon sources.
- `scripts/build_site.py` — build script that converts `src/content/` and `src/assets/` into the static site.
- `README.md`, `requirements.txt`, `.gitignore`, `.nojekyll` — repository metadata.

### Generated output (do not edit)

The following are rebuilt by `scripts/build_site.py` and committed only because GitHub Pages serves them directly:

- `index.html`, `preset-format.html`, `*.html` — generated static pages and `404.html`.
- `version.json` — generated build ID used by the client-side stale-page check.
- `assets/` — copied/generated site assets (`assets/css/style.css`, `assets/js/site.js`, `assets/js/search-index.js`, `assets/img/favicon.svg`).

Generated HTML files begin with a `GENERATED FILE` comment; the build script also marks generated CSS/JS/SVG copies and `assets/js/search-index.js`.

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

This repository is pushed to the project's `gh-pages` branch:

```bash
git push -u origin gh-pages
```

GitHub Pages serves the generated HTML directly from the repository root; no server-side build is needed. In the repository settings, select the `gh-pages` branch (root) as the Pages source if it is not enabled automatically.

## Editing docs

Edit the Markdown files in `src/content/` or the assets in `src/assets/`, then run `python3 scripts/build_site.py` to regenerate the root HTML pages and `assets/`. Internal links can use the same wiki-style slugs as the source documentation (for example `[ores](ores)` or `[V9](v9)`); the build script rewrites them to the generated `.html` pages.

## License

The documentation is part of the CubicWorldGen project; see the main repository for project licensing details.

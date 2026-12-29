/* GENERATED FILE — source: src/assets/js/site.js. Rebuild with scripts/build_site.py. */
(() => {
  "use strict";

  const root = document.documentElement;

  // Theme toggle
  const themeKey = "cwg-docs-theme";
  const savedTheme = localStorage.getItem(themeKey);
  if (savedTheme === "dark" || savedTheme === "light") {
    root.dataset.theme = savedTheme;
  } else if (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches) {
    root.dataset.theme = "dark";
  }

  const themeButton = document.getElementById("theme-toggle");
  const syncThemeButton = () => {
    if (!themeButton) return;
    const isDark = root.dataset.theme === "dark";
    themeButton.setAttribute("aria-label", isDark ? "Switch to light theme" : "Switch to dark theme");
  };
  syncThemeButton();
  if (themeButton) {
    themeButton.addEventListener("click", () => {
      root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
      localStorage.setItem(themeKey, root.dataset.theme);
      syncThemeButton();
    });
  }

  // Mobile navigation
  const body = document.body;
  const navToggle = document.getElementById("nav-toggle");
  const backdrop = document.getElementById("sidebar-backdrop");
  const setSidebarOpen = (open) => {
    body.classList.toggle("sidebar-open", open);
    if (navToggle) navToggle.setAttribute("aria-expanded", String(open));
  };
  if (navToggle) {
    navToggle.addEventListener("click", () => setSidebarOpen(!body.classList.contains("sidebar-open")));
  }
  if (backdrop) {
    backdrop.addEventListener("click", () => setSidebarOpen(false));
  }
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") setSidebarOpen(false);
  });

  // Filter sidebar navigation
  const navFilter = document.getElementById("nav-filter");
  if (navFilter) {
    navFilter.addEventListener("input", () => {
      const query = navFilter.value.trim().toLowerCase();
      document.querySelectorAll(".sidebar-nav .nav-group").forEach((group) => {
        let visibleInGroup = 0;
        group.querySelectorAll(".nav-link").forEach((link) => {
          const haystack = `${link.textContent} ${link.dataset.title || ""}`.toLowerCase();
          const show = !query || haystack.includes(query);
          link.closest("li").classList.toggle("nav-item-hidden", !show);
          if (show) visibleInGroup += 1;
        });
        group.querySelectorAll(".nav-subgroup").forEach((subgroup) => {
          const anyVisible = Array.from(subgroup.querySelectorAll(".nav-link")).some(
            (link) => !link.closest("li").classList.contains("nav-item-hidden")
          );
          subgroup.classList.toggle("nav-item-hidden", !anyVisible);
        });
        group.classList.toggle("nav-group-hidden", visibleInGroup === 0);
      });
    });
  }

  // Copy buttons for code blocks
  document.querySelectorAll(".markdown-body pre").forEach((pre) => {
    const wrapper = document.createElement("div");
    wrapper.className = "code-block";
    pre.parentNode.insertBefore(wrapper, pre);
    wrapper.appendChild(pre);
    const button = document.createElement("button");
    button.type = "button";
    button.className = "copy-button";
    button.textContent = "Copy";
    button.setAttribute("aria-label", "Copy code to clipboard");
    button.addEventListener("click", async () => {
      const text = pre.innerText;
      try {
        if (navigator.clipboard && window.isSecureContext) {
          await navigator.clipboard.writeText(text);
        } else {
          const area = document.createElement("textarea");
          area.value = text;
          area.style.position = "fixed";
          area.style.opacity = "0";
          document.body.appendChild(area);
          area.select();
          document.execCommand("copy");
          area.remove();
        }
        button.textContent = "Copied!";
        setTimeout(() => (button.textContent = "Copy"), 1400);
      } catch (err) {
        button.textContent = "Copy failed";
        setTimeout(() => (button.textContent = "Copy"), 1400);
      }
    });
    wrapper.appendChild(button);
  });

  // Heading anchors
  document.querySelectorAll(".markdown-body h1[id], .markdown-body h2[id], .markdown-body h3[id], .markdown-body h4[id]").forEach((heading) => {
    const anchor = document.createElement("a");
    anchor.className = "heading-anchor";
    anchor.href = `#${heading.id}`;
    anchor.setAttribute("aria-label", "Link to this section");
    anchor.textContent = "#";
    heading.prepend(anchor);
  });

  // Collapsible sections
  const article = document.querySelector(".markdown-body");
  if (article) {
    const h2s = Array.from(article.children).filter((el) => el.tagName === "H2");
    const collapsibleSections = [];

    h2s.forEach((heading) => {
      const content = document.createElement("div");
      content.className = "section-content";
      const nodes = [];
      let node = heading.nextSibling;
      while (node && !(node.nodeType === 1 && node.tagName === "H2")) {
        nodes.push(node);
        node = node.nextSibling;
      }
      nodes.forEach((n) => content.appendChild(n));
      heading.parentNode.insertBefore(content, heading.nextSibling);

      const headingText = heading.textContent.replace(/^#\s*/, "").trim();
      const button = document.createElement("button");
      button.type = "button";
      button.className = "section-toggle";
      button.setAttribute("aria-expanded", "true");
      button.setAttribute("aria-label", "Collapse section");
      button.title = "Collapse section";
      button.innerHTML =
        '<span class="section-toggle-icon" aria-hidden="true">▾</span>' +
        '<span class="section-toggle-label">Hide section</span>';
      heading.appendChild(button);

      const hint = document.createElement("div");
      hint.className = "section-collapsed-hint";
      hint.hidden = true;
      hint.innerHTML =
        'This section is collapsed. Use the <strong>Show section</strong> button above to expand it.';
      heading.parentNode.insertBefore(hint, content);

      const icon = button.querySelector(".section-toggle-icon");
      const label = button.querySelector(".section-toggle-label");
      const setOpen = (open) => {
        content.hidden = !open;
        hint.hidden = open;
        icon.textContent = open ? "▾" : "▸";
        label.textContent = open ? "Hide section" : "Show section";
        button.setAttribute("aria-expanded", String(open));
        button.setAttribute("aria-label", open ? "Collapse section" : "Expand section");
        button.title = open ? "Collapse section" : "Expand section";
      };

      const toggle = () => setOpen(content.hidden);
      button.addEventListener("click", (event) => {
        event.preventDefault();
        event.stopPropagation();
        toggle();
      });
      heading.addEventListener("click", (event) => {
        if (event.target.closest("a") || event.target.closest("button")) return;
        toggle();
      });

      const autoCollapse = /^Technical\b/i.test(headingText);
      setOpen(!autoCollapse);
      collapsibleSections.push({ heading, content, setOpen });
    });

    if (collapsibleSections.length > 0) {
      const controls = document.createElement("div");
      controls.className = "section-controls";
      const collapseAll = document.createElement("button");
      collapseAll.type = "button";
      collapseAll.textContent = "Collapse all sections";
      const expandAll = document.createElement("button");
      expandAll.type = "button";
      expandAll.textContent = "Expand all sections";
      collapseAll.addEventListener("click", () => collapsibleSections.forEach((s) => s.setOpen(false)));
      expandAll.addEventListener("click", () => collapsibleSections.forEach((s) => s.setOpen(true)));
      controls.append(collapseAll, expandAll);
      const firstHeading = collapsibleSections[0].heading;
      firstHeading.parentNode.insertBefore(controls, firstHeading);
    }

    const openSectionForHash = () => {
      if (!location.hash) return;
      const target = document.getElementById(decodeURIComponent(location.hash.slice(1)));
      if (!target) return;
      collapsibleSections.forEach((section) => {
        if (section.content.contains(target) || section.content === target) {
          section.setOpen(true);
        }
      });
    };
    window.addEventListener("hashchange", openSectionForHash);
    openSectionForHash();
  }

  // Table of contents scrollspy
  const tocLinks = Array.from(document.querySelectorAll(".toc a[href^='#']"));
  if (tocLinks.length > 0 && "IntersectionObserver" in window) {
    const byId = new Map();
    tocLinks.forEach((link) => {
      const id = decodeURIComponent(link.getAttribute("href").slice(1));
      const heading = document.getElementById(id);
      if (heading) byId.set(heading, link);
    });
    const visible = new Set();
    const setActive = () => {
      let current = null;
      for (const link of tocLinks) {
        if (visible.has(link)) {
          current = link;
          break;
        }
      }
      if (!current) {
        const hash = location.hash ? decodeURIComponent(location.hash.slice(1)) : "";
        const match = tocLinks.find((link) => link.getAttribute("href") === `#${hash}`);
        current = match || null;
      }
      tocLinks.forEach((link) => link.classList.toggle("active", link === current));
    };
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          const link = byId.get(entry.target);
          if (!link) return;
          if (entry.isIntersecting) visible.add(link);
          else visible.delete(link);
        });
        setActive();
      },
      { rootMargin: "-90px 0px -68% 0px", threshold: [0, 1] }
    );
    byId.forEach((_, heading) => observer.observe(heading));
    window.addEventListener("hashchange", setActive);
  }

  // Search page
  const searchInput = document.getElementById("search-input");
  const searchResults = document.getElementById("search-results");
  const searchStatus = document.getElementById("search-status");
  const searchIndex = window.CWG_SEARCH_INDEX;
  if (searchInput && searchResults && searchStatus && Array.isArray(searchIndex)) {
    const escapeHtml = (value) =>
      value.replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]));
    const escapeRegex = (value) => value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

    const highlight = (text, terms) => {
      let out = escapeHtml(text);
      if (!terms.length) return out;
      const pattern = new RegExp(`(${terms.map((term) => escapeRegex(escapeHtml(term))).join("|")})`, "gi");
      return out.replace(pattern, "<mark>$1</mark>");
    };

    const snippetFor = (entry, terms) => {
      const haystack = `${entry.text} ${entry.headings.join(" ")}`;
      const lower = haystack.toLowerCase();
      let position = -1;
      for (const term of terms) {
        const idx = lower.indexOf(term);
        if (idx !== -1 && (position === -1 || idx < position)) position = idx;
      }
      if (position === -1) return entry.text.slice(0, 190);
      const start = Math.max(0, position - 70);
      const end = Math.min(haystack.length, position + 170);
      return `${start > 0 ? "…" : ""}${haystack.slice(start, end)}${end < haystack.length ? "…" : ""}`;
    };

    const runSearch = () => {
      const query = searchInput.value.trim().toLowerCase();
      const terms = query.split(/\s+/).filter(Boolean);
      if (!terms.length) {
        searchStatus.textContent = "Type one or more words to search all documentation pages.";
        searchResults.innerHTML = "";
        return;
      }
      const results = [];
      for (const entry of searchIndex) {
        const title = entry.title.toLowerCase();
        const label = entry.label.toLowerCase();
        const headings = entry.headings.join(" ").toLowerCase();
        const text = entry.text.toLowerCase();
        let score = 0;
        let allMatch = true;
        for (const term of terms) {
          const inTitle = title.includes(term);
          const inLabel = label.includes(term);
          const inHeadings = headings.includes(term);
          const inText = text.includes(term);
          if (!inTitle && !inLabel && !inHeadings && !inText) {
            allMatch = false;
            break;
          }
          if (inTitle) score += 8;
          if (inLabel && !inTitle) score += 5;
          if (inHeadings) score += 3;
          if (inText) score += 1;
        }
        if (allMatch) results.push({ entry, score });
      }
      results.sort((a, b) => b.score - a.score || a.entry.title.localeCompare(b.entry.title));
      const shown = results.slice(0, 40);
      searchStatus.textContent = results.length
        ? `${results.length} result${results.length === 1 ? "" : "s"}${results.length > shown.length ? ` (showing first ${shown.length})` : ""}`
        : "No matching pages found.";
      searchResults.innerHTML = shown
        .map(({ entry }) => {
          const snippet = snippetFor(entry, terms);
          return `<article class="search-result">
            <div class="search-result-meta">${escapeHtml(entry.group || "Documentation")}</div>
            <h2><a href="${escapeHtml(entry.url)}">${highlight(entry.title, terms)}</a></h2>
            <p>${highlight(snippet, terms)}</p>
          </article>`;
        })
        .join("");
    };

    const initialQuery = new URLSearchParams(location.search).get("q") || "";
    if (initialQuery) searchInput.value = initialQuery;
    runSearch();
    searchInput.addEventListener("input", () => {
      runSearch();
      const value = searchInput.value.trim();
      const url = new URL(location.href);
      if (value) url.searchParams.set("q", value);
      else url.searchParams.delete("q");
      history.replaceState(null, "", url);
    });
    searchInput.focus();
  }
})();

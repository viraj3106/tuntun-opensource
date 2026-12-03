// Feature-detect native Popover API; load polyfill only when missing
if (!Object.hasOwn(HTMLElement.prototype, "popover")) {
  import("https://unpkg.com/@oddbird/popover-polyfill@latest/dist/popover.min.js").catch(() => {});
}

// =========================================
// 1. RESPONSIVE NAVBAR (measure-based is-wide)
// =========================================
const siteHeader = document.getElementById("siteHeader");
const headerInner = siteHeader.querySelector(".header-inner");
const siteMenu = document.getElementById("site-menu");
let lastHeaderWidth = 0;

function updateNavbarLayout() {
  const currentWidth = headerInner.clientWidth;
  const wasWide = siteHeader.classList.contains("is-wide");
  if (!wasWide && currentWidth <= lastHeaderWidth) return;
  lastHeaderWidth = currentWidth;

  const wasOpen = !wasWide && siteMenu.matches(":popover-open");
  siteHeader.classList.add("is-measuring");
  siteHeader.classList.add("is-wide");
  const fitsWide = headerInner.scrollWidth <= headerInner.clientWidth;
  siteHeader.classList.toggle("is-wide", fitsWide);

  if (fitsWide) {
    siteMenu.removeAttribute("popover");
  } else {
    siteMenu.setAttribute("popover", "auto");
    if (wasOpen && typeof siteMenu.showPopover === "function") {
      try { siteMenu.showPopover(); } catch (_) {}
    }
  }

  requestAnimationFrame(() => siteHeader.classList.remove("is-measuring"));
}

const navObserver = new ResizeObserver(updateNavbarLayout);
navObserver.observe(headerInner);
updateNavbarLayout();

// =========================================
// 2. TWO-STATE DARK MODE TOGGLE
// =========================================
const colorSchemeMeta = document.querySelector('meta[name="color-scheme"]');
const themeToggle = document.getElementById("themeToggle");
const darkQuery = window.matchMedia("(prefers-color-scheme: dark)");

function getRenderedScheme() {
  const content = colorSchemeMeta.content;
  if (content === "light" || content === "dark") return content;
  return darkQuery.matches ? "dark" : "light";
}

themeToggle.addEventListener("click", () => {
  const target = getRenderedScheme() === "dark" ? "light" : "dark";
  const system = darkQuery.matches ? "dark" : "light";
  try {
    if (target === system) {
      localStorage.removeItem("color-scheme");
    } else {
      localStorage.setItem("color-scheme", target);
    }
  } catch (_) {}
  colorSchemeMeta.content = target === system ? "light dark" : target;
});

window.addEventListener("storage", (e) => {
  if (e.key === "color-scheme") {
    colorSchemeMeta.content = e.newValue ?? "light dark";
  }
});

// =========================================
// 3. LEFT SIDEBAR DRAWER & ACCORDIONS
// =========================================
const leftSidebar = document.getElementById("leftSidebar");
const sidebarToggleBtn = document.getElementById("sidebarToggleBtn");
const sidebarCloseBtn = document.getElementById("sidebarCloseBtn");
const drawerBackdrop = document.getElementById("drawerBackdrop");

function setDrawerOpen(open) {
  leftSidebar.classList.toggle("is-open", open);
  drawerBackdrop.classList.toggle("hidden", !open);
  sidebarToggleBtn.setAttribute("aria-expanded", String(open));
}

sidebarToggleBtn.addEventListener("click", () => setDrawerOpen(true));
sidebarCloseBtn.addEventListener("click", () => setDrawerOpen(false));
drawerBackdrop.addEventListener("click", () => setDrawerOpen(false));
document.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && leftSidebar.classList.contains("is-open")) {
    setDrawerOpen(false);
  }
});

document.querySelectorAll(".group-toggle").forEach((btn) => {
  btn.addEventListener("click", () => {
    const group = btn.closest(".curriculum-group");
    const isOpen = group.classList.toggle("open");
    btn.setAttribute("aria-expanded", String(isOpen));
  });
});

document.querySelectorAll("#curriculumNav a").forEach((link) => {
  link.addEventListener("click", () => {
    if (window.innerWidth <= 860) setDrawerOpen(false);
  });
});

// =========================================
// 4. SCROLLSPY & READING PROGRESS
// =========================================
const sections = Array.from(document.querySelectorAll("main .tutorial-section"));
const tocLinks = Array.from(document.querySelectorAll("#tocNav a"));
const sidebarLinks = Array.from(document.querySelectorAll("#curriculumNav a"));
const stripLinks = Array.from(document.querySelectorAll(".topic-strip a"));
const progressFill = document.getElementById("progressFill");
const progressPercent = document.getElementById("progressPercent");

function setActiveSection(id) {
  sidebarLinks.forEach((a) => {
    const active = a.getAttribute("href") === `#${id}`;
    a.classList.toggle("active", active);
    a.setAttribute("aria-current", active ? "true" : "false");
  });
  stripLinks.forEach((a) => {
    a.classList.toggle("active", a.getAttribute("href") === `#${id}`);
  });
}

if (CSS.supports("scroll-target-group: auto")) {
  const syncAriaCurrent = () => {
    const currentLink = document.querySelector("#tocNav a:target-current");
    tocLinks.forEach((link) => {
      link.setAttribute("aria-current", link === currentLink ? "true" : "false");
    });
    if (currentLink) {
      setActiveSection(currentLink.getAttribute("href").slice(1));
    }
  };
  syncAriaCurrent();
  document.addEventListener("scrollend", syncAriaCurrent);
} else {
  const spyObserver = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          const id = entry.target.id;
          tocLinks.forEach((link) => {
            const isActive = link.getAttribute("href") === `#${id}`;
            link.classList.toggle("target-current", isActive);
            link.setAttribute("aria-current", isActive ? "true" : "false");
          });
          setActiveSection(id);
        }
      }
    },
    { rootMargin: "-35% 0px -55% 0px", threshold: 0 }
  );
  sections.forEach((s) => spyObserver.observe(s));
}

function updateReadingProgress() {
  const doc = document.documentElement;
  const maxScroll = doc.scrollHeight - doc.clientHeight;
  const pct = maxScroll > 0 ? Math.min(100, Math.round((window.scrollY / maxScroll) * 100)) : 0;
  progressFill.style.inlineSize = `${pct}%`;
  progressPercent.textContent = `${pct}%`;
}

window.addEventListener("scroll", updateReadingProgress, { passive: true });
updateReadingProgress();

// =========================================
// 5. RUNNABLE CODE CARDS & COPY BUTTONS
// =========================================
document.querySelectorAll(".code-card").forEach((card) => {
  const codeEl = card.querySelector("code");
  const copyBtn = card.querySelector(".btn-copy");
  const runBtn = card.querySelector(".btn-run");
  const outputWrap = card.querySelector(".code-output");
  const outputPre = card.querySelector(".output-pre");
  const canvas = card.querySelector(".inline-canvas");

  if (copyBtn) {
    copyBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(codeEl.textContent);
        const orig = copyBtn.textContent;
        copyBtn.textContent = "Copied!";
        setTimeout(() => { copyBtn.textContent = orig; }, 1400);
      } catch (_) {}
    });
  }

  if (runBtn && window.TuntunRunner) {
    runBtn.addEventListener("click", () => {
      const result = window.TuntunRunner.run(codeEl.textContent);
      outputWrap.classList.remove("hidden");
      outputPre.classList.toggle("is-error", !result.ok);

      if (result.ok) {
        outputPre.textContent = result.output.length
          ? result.output.join("\n")
          : "(Program finished with no console output)";
      } else {
        outputPre.textContent = result.error;
      }

      if (canvas) {
        if (result.canvasDraws.length > 0) {
          canvas.classList.remove("hidden");
          const ctx = canvas.getContext("2d");
          ctx.clearRect(0, 0, canvas.width, canvas.height);
          ctx.font = "bold 18px Inter, sans-serif";
          ctx.fillStyle = "#0f172a";
          for (const draw of result.canvasDraws) {
            ctx.fillText(draw.text, draw.x, draw.y);
          }
        } else {
          canvas.classList.add("hidden");
        }
      }
    });
  }
});

// =========================================
// 6. RESPONSIVE TABLE CELL LABELS
// =========================================
document.querySelectorAll("table[data-labels]").forEach((table) => {
  const labels = table.dataset.labels.split(",");
  table.querySelectorAll("tbody tr").forEach((tr) => {
    const cells = tr.children;
    for (let i = 0; i < cells.length; i++) {
      if (cells[i].tagName === "TD" && labels[i]) {
        cells[i].setAttribute("data-label", labels[i].trim());
      }
    }
  });
});

// =========================================
// 7. LIVE TOPIC SEARCH (/)
// =========================================
const searchInput = document.getElementById("topicSearch");
const searchResults = document.getElementById("searchResults");

const searchIndex = sections.map((sec) => {
  const h = sec.querySelector("h2") || document.querySelector("h1");
  return {
    id: sec.id,
    title: h ? h.textContent.trim() : sec.id,
    text: sec.textContent.toLowerCase()
  };
});

function renderSearch(query) {
  const q = query.trim().toLowerCase();
  if (!q) {
    searchResults.classList.add("hidden");
    return;
  }
  const matches = searchIndex.filter(
    (item) => item.title.toLowerCase().includes(q) || item.text.includes(q)
  );
  searchResults.innerHTML = "";
  if (matches.length === 0) {
    const empty = document.createElement("div");
    empty.className = "search-result-empty";
    empty.textContent = `No topics matching "${query}"`;
    searchResults.appendChild(empty);
  } else {
    for (const m of matches.slice(0, 8)) {
      const a = document.createElement("a");
      a.className = "search-result-item";
      a.href = `#${m.id}`;
      a.textContent = m.title;
      a.addEventListener("click", () => searchResults.classList.add("hidden"));
      searchResults.appendChild(a);
    }
  }
  searchResults.classList.remove("hidden");
}

searchInput.addEventListener("input", (e) => renderSearch(e.target.value));
document.addEventListener("click", (e) => {
  if (!e.target.closest(".search-box")) {
    searchResults.classList.add("hidden");
  }
});
document.addEventListener("keydown", (e) => {
  if (e.key === "/" && !e.target.matches("input, textarea, [contenteditable]")) {
    e.preventDefault();
    searchInput.focus();
  }
});

// =========================================
// 8. INTERACTIVE QUIZ
// =========================================
document.querySelectorAll(".quiz-question").forEach((q) => {
  const answer = Number(q.dataset.answer);
  const feedback = q.querySelector(".q-feedback");
  const opts = q.querySelectorAll(".q-opt");

  opts.forEach((btn) => {
    btn.addEventListener("click", () => {
      const picked = Number(btn.dataset.idx);
      opts.forEach((b) => b.classList.remove("is-correct", "is-wrong"));
      if (picked === answer) {
        btn.classList.add("is-correct");
        feedback.textContent = "✓ Correct!";
      } else {
        btn.classList.add("is-wrong");
        feedback.textContent = "✕ Not quite — try again!";
      }
    });
  });
});

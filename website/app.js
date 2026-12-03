(function () {
  "use strict";

  // Feature-detect native Popover API; load polyfill only when missing
  if (!Object.hasOwn(HTMLElement.prototype, "popover")) {
    const s = document.createElement("script");
    s.src = "https://unpkg.com/@oddbird/popover-polyfill@latest/dist/popover.min.js";
    s.async = true;
    document.head.appendChild(s);
  }

  // =========================================
  // 1. RESPONSIVE NAVBAR (measure-based is-wide)
  // =========================================
  const siteHeader = document.getElementById("siteHeader");
  const headerInner = siteHeader && siteHeader.querySelector(".header-inner");
  const siteMenu = document.getElementById("site-menu");
  let lastHeaderWidth = 0;

  function isPopoverOpen(el) {
    try {
      return Boolean(el && el.matches(":popover-open"));
    } catch (_) {
      return false;
    }
  }

  function updateNavbarLayout() {
    if (!siteHeader || !headerInner || !siteMenu) return;
    const currentWidth = headerInner.clientWidth;
    const wasWide = siteHeader.classList.contains("is-wide");
    if (!wasWide && currentWidth <= lastHeaderWidth) return;
    lastHeaderWidth = currentWidth;

    const wasOpen = !wasWide && isPopoverOpen(siteMenu);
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

  if (headerInner && typeof ResizeObserver !== "undefined") {
    new ResizeObserver(updateNavbarLayout).observe(headerInner);
  }
  updateNavbarLayout();

  // =========================================
  // 2. TWO-STATE DARK MODE TOGGLE
  // =========================================
  const colorSchemeMeta = document.querySelector('meta[name="color-scheme"]');
  const themeToggle = document.getElementById("themeToggle");
  const darkQuery = window.matchMedia("(prefers-color-scheme: dark)");

  function getRenderedScheme() {
    const content = colorSchemeMeta ? colorSchemeMeta.content : "light dark";
    if (content === "light" || content === "dark") return content;
    return darkQuery.matches ? "dark" : "light";
  }

  function syncSwitchState() {
    if (themeToggle) {
      themeToggle.setAttribute("aria-checked", String(getRenderedScheme() === "dark"));
    }
  }

  if (themeToggle && colorSchemeMeta) {
    syncSwitchState();

    themeToggle.addEventListener("click", () => {
      const target = getRenderedScheme() === "dark" ? "light" : "dark";
      const system = darkQuery.matches ? "dark" : "light";

      const applyTheme = () => {
        try {
          if (target === system) {
            localStorage.removeItem("color-scheme");
          } else {
            localStorage.setItem("color-scheme", target);
          }
        } catch (_) {}
        colorSchemeMeta.content = target === system ? "light dark" : target;
        syncSwitchState();
      };

      const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      if (typeof document.startViewTransition !== "function" || reduceMotion) {
        applyTheme();
        return;
      }

      const makeWavePolygon = (basePct, ampPct, phase) => {
        const steps = 10;
        const pts = ["0% 0%"];
        for (let i = 0; i <= steps; i++) {
          const y = (i / steps) * 100;
          const x = basePct + Math.sin((i / steps) * Math.PI * 2 + phase) * ampPct;
          pts.push(`${x.toFixed(1)}% ${y.toFixed(1)}%`);
        }
        pts.push("0% 100%");
        return `polygon(${pts.join(", ")})`;
      };

      const transition = document.startViewTransition(applyTheme);
      transition.ready
        .then(() => {
          document.documentElement.animate(
            {
              clipPath: [
                makeWavePolygon(-12, 8, 0),
                makeWavePolygon(22, 10, 1.4),
                makeWavePolygon(55, 11, 2.8),
                makeWavePolygon(88, 9, 4.2),
                makeWavePolygon(115, 0, 5.5)
              ]
            },
            {
              duration: 1300,
              easing: "cubic-bezier(0.37, 0, 0.63, 1)",
              pseudoElement: "::view-transition-new(root)"
            }
          );
        })
        .catch(() => {});
    });

    window.addEventListener("storage", (e) => {
      if (e.key === "color-scheme") {
        colorSchemeMeta.content = e.newValue ?? "light dark";
        syncSwitchState();
      }
    });

    darkQuery.addEventListener("change", syncSwitchState);
  }

  // =========================================
  // 3. LEFT SIDEBAR DRAWER & ACCORDIONS
  // =========================================
  const leftSidebar = document.getElementById("leftSidebar");
  const sidebarToggleBtn = document.getElementById("sidebarToggleBtn");
  const sidebarCloseBtn = document.getElementById("sidebarCloseBtn");
  const drawerBackdrop = document.getElementById("drawerBackdrop");

  function setDrawerOpen(open) {
    if (!leftSidebar || !drawerBackdrop || !sidebarToggleBtn) return;
    leftSidebar.classList.toggle("is-open", open);
    drawerBackdrop.classList.toggle("hidden", !open);
    sidebarToggleBtn.setAttribute("aria-expanded", String(open));
  }

  if (sidebarToggleBtn) sidebarToggleBtn.addEventListener("click", () => setDrawerOpen(true));
  if (sidebarCloseBtn) sidebarCloseBtn.addEventListener("click", () => setDrawerOpen(false));
  if (drawerBackdrop) drawerBackdrop.addEventListener("click", () => setDrawerOpen(false));
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && leftSidebar && leftSidebar.classList.contains("is-open")) {
      setDrawerOpen(false);
    }
  });

  document.querySelectorAll(".group-toggle").forEach((btn) => {
    btn.addEventListener("click", () => {
      const group = btn.closest(".curriculum-group");
      if (!group) return;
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
      let currentLink = null;
      try {
        currentLink = document.querySelector("#tocNav a:target-current");
      } catch (_) {}
      tocLinks.forEach((link) => {
        link.setAttribute("aria-current", link === currentLink ? "true" : "false");
      });
      if (currentLink) {
        setActiveSection(currentLink.getAttribute("href").slice(1));
      }
    };
    syncAriaCurrent();
    document.addEventListener("scrollend", syncAriaCurrent);
  } else if (typeof IntersectionObserver !== "undefined") {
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
    if (!progressFill || !progressPercent) return;
    const doc = document.documentElement;
    const maxScroll = doc.scrollHeight - doc.clientHeight;
    const pct = maxScroll > 0 ? Math.min(100, Math.round((window.scrollY / maxScroll) * 100)) : 0;
    progressFill.style.inlineSize = `${pct}%`;
    progressPercent.textContent = `${pct}%`;
  }

  window.addEventListener("scroll", updateReadingProgress, { passive: true });
  updateReadingProgress();

  // =========================================
  // 4B. LENIS BUTTER-SMOOTH SCROLLING
  // =========================================
  const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  let lenis = null;

  if (typeof window.Lenis === "function" && !prefersReducedMotion) {
    lenis = new window.Lenis({
      duration: 1.15,
      easing: (t) => Math.min(1, 1.001 - Math.pow(2, -10 * t)),
      smoothWheel: true,
      touchMultiplier: 1.5
    });

    lenis.on("scroll", updateReadingProgress);

    function raf(time) {
      lenis.raf(time);
      requestAnimationFrame(raf);
    }
    requestAnimationFrame(raf);

    // Smooth anchor navigation with sticky header + topic-strip offset
    document.querySelectorAll('a[href^="#"]').forEach((anchor) => {
      anchor.addEventListener("click", (e) => {
        const hash = anchor.getAttribute("href");
        if (!hash || hash === "#") return;
        const target = document.querySelector(hash);
        if (!target) return;
        e.preventDefault();
        lenis.scrollTo(target, {
          offset: -120,
          duration: 1.1,
          onComplete: () => {
            if (history.replaceState) {
              history.replaceState(null, "", hash);
            }
          }
        });
      });
    });
  }

  // =========================================
  // 4C. SLOW SCROLL TEXT REVEAL
  // =========================================
  const revealTargets = document.querySelectorAll(
    ".article-main .tutorial-section > h2, " +
    ".article-main .tutorial-section > p:not(.lead), " +
    ".article-main .tutorial-section > .styled-list, " +
    ".article-main .tutorial-section > .gfg-callout, " +
    ".article-main .tutorial-section > .code-card, " +
    ".article-main .tutorial-section > .table-wrapper, " +
    ".article-main .tutorial-section > .two-col-cards, " +
    ".article-main .quiz-question, " +
    ".article-main .bottom-cta"
  );

  if (revealTargets.length > 0) {
    if (prefersReducedMotion || typeof IntersectionObserver === "undefined") {
      revealTargets.forEach((el) => el.classList.add("is-revealed"));
    } else {
      revealTargets.forEach((el) => el.classList.add("reveal-on-scroll"));

      const revealObserver = new IntersectionObserver(
        (entries, obs) => {
          for (const entry of entries) {
            if (entry.isIntersecting) {
              entry.target.classList.add("is-revealed");
              obs.unobserve(entry.target);
            }
          }
        },
        { threshold: 0.08, rootMargin: "0px 0px -36px 0px" }
      );

      revealTargets.forEach((el) => revealObserver.observe(el));
    }
  }

  // =========================================
  // 5. COPY BUTTONS (modern-web-guidance copy-button + legacy fallback)
  // =========================================
  const copyTimers = new WeakMap();
  let lastCopyMessage = "";

  function legacyCopy(text) {
    const previousFocus = document.activeElement;
    const field = Object.assign(document.createElement("textarea"), { value: text });
    field.setAttribute("readonly", "");
    field.style.cssText = "position:fixed;inset-block-start:0;opacity:0";
    document.body.append(field);
    field.select();
    try {
      return document.execCommand("copy");
    } finally {
      field.remove();
      if (previousFocus && typeof previousFocus.focus === "function") {
        previousFocus.focus({ preventScroll: true });
      }
    }
  }

  function reportCopy(button, ok) {
    const tip = button.nextElementSibling;
    clearTimeout(copyTimers.get(button));
    button.removeAttribute("data-copied");
    button.removeAttribute("data-failed");

    let message = ok ? "Copied" : "Copy failed";
    if (message === lastCopyMessage) message += "\u00A0";
    lastCopyMessage = message;

    if (tip) tip.textContent = "";
    void button.offsetWidth;
    button.setAttribute(ok ? "data-copied" : "data-failed", "");
    button.textContent = ok ? "Copied!" : "Failed";
    if (tip) requestAnimationFrame(() => { tip.textContent = message; });

    copyTimers.set(
      button,
      setTimeout(() => {
        button.removeAttribute("data-copied");
        button.removeAttribute("data-failed");
        button.textContent = "Copy";
        if (tip) tip.textContent = "";
      }, 2000)
    );
  }

  async function copyFromTarget(button, target) {
    if (!target) return;
    const text = target.matches("input, textarea")
      ? target.value
      : (target.innerText || target.textContent || "").trim();
    if (!text) return;

    try {
      if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
        await navigator.clipboard.writeText(text);
      } else if (!legacyCopy(text)) {
        throw new Error("Copy failed");
      }
      reportCopy(button, true);
    } catch (_) {
      try {
        if (legacyCopy(text)) {
          reportCopy(button, true);
        } else {
          reportCopy(button, false);
        }
      } catch (_) {
        reportCopy(button, false);
      }
    }
  }

  // Upgrade each .code-card's Copy button with Invoker Commands + live region tip
  document.querySelectorAll(".code-card").forEach((card, idx) => {
    const codeEl = card.querySelector("code");
    const copyBtn = card.querySelector(".btn-copy");
    if (codeEl && copyBtn) {
      if (!codeEl.id) codeEl.id = `tuntun-code-${idx + 1}`;
      copyBtn.setAttribute("command", "--copy");
      copyBtn.setAttribute("commandfor", codeEl.id);

      if (!copyBtn.parentElement.classList.contains("copy-wrap")) {
        const wrap = document.createElement("span");
        wrap.className = "copy-wrap";
        copyBtn.parentNode.insertBefore(wrap, copyBtn);
        wrap.appendChild(copyBtn);
        const tip = document.createElement("span");
        tip.className = "copy-tip";
        tip.setAttribute("role", "status");
        wrap.appendChild(tip);
      }
    }
  });

  if ("CommandEvent" in window) {
    document.addEventListener(
      "command",
      (event) => {
        if (event.command === "--copy" && event.source) {
          copyFromTarget(event.source, event.target);
        }
      },
      true
    );
  } else {
    document.addEventListener("click", (event) => {
      if (event.defaultPrevented) return;
      const button = event.target.closest('button[command="--copy"]');
      if (!button) return;
      const target = document.getElementById(button.getAttribute("commandfor"));
      if (target) copyFromTarget(button, target);
    });
  }

  // =========================================
  // 6. RUNNABLE TUNTUN CODE CARDS
  // =========================================
  document.querySelectorAll(".code-card").forEach((card) => {
    const codeEl = card.querySelector("code");
    const runBtn = card.querySelector(".btn-run");
    const outputWrap = card.querySelector(".code-output");
    const outputPre = card.querySelector(".output-pre");
    const canvas = card.querySelector(".inline-canvas");

    if (runBtn && codeEl && outputWrap && outputPre) {
      runBtn.addEventListener("click", () => {
        if (!window.TuntunRunner) {
          outputWrap.classList.remove("hidden");
          outputPre.classList.add("is-error");
          outputPre.textContent = "Error: TuntunRunner failed to load.";
          return;
        }

        const source = (codeEl.innerText || codeEl.textContent || "").replace(/\u00A0/g, " ");
        const result = window.TuntunRunner.run(source);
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
  // 7. RESPONSIVE TABLE CELL LABELS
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
  // 8. LIVE TOPIC SEARCH (/)
  // =========================================
  const searchInput = document.getElementById("topicSearch");
  const searchResults = document.getElementById("searchResults");

  if (searchInput && searchResults) {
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
  }

  // =========================================
  // 9. INTERACTIVE QUIZ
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
          if (feedback) feedback.textContent = "✓ Correct!";
        } else {
          btn.classList.add("is-wrong");
          if (feedback) feedback.textContent = "✕ Not quite — try again!";
        }
      });
    });
  });
})();

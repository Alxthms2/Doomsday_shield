// Doomsday Shield – content script
(() => {
  const { classify, makeRegex } = window.DoomsdayTerms;
  const host = location.hostname.replace(/^www\./, "");

  // Whole "cards" to blur per site, so one match hides the full post/video
  const SITE_CARDS = {
    "x.com": ['article[data-testid="tweet"]', '[data-testid="trend"]', '[data-testid="UserCell"]'],
    "twitter.com": ['article[data-testid="tweet"]', '[data-testid="trend"]'],
    "youtube.com": [
      "ytd-rich-item-renderer", "ytd-video-renderer", "ytd-compact-video-renderer",
      "ytd-grid-video-renderer", "ytd-reel-item-renderer", "ytd-comment-thread-renderer",
      "ytd-playlist-renderer", "ytm-shorts-lockup-view-model", "yt-lockup-view-model",
      "ytd-watch-metadata", "ytd-notification-renderer"
    ],
    "m.youtube.com": ["ytm-video-with-context-renderer", "ytm-compact-video-renderer", "ytm-comment-thread-renderer", "ytm-shorts-lockup-view-model"],
    "reddit.com": ["shreddit-post", "shreddit-comment", "faceplate-tracker[source='search']", "search-telemetry-tracker", "article"],
    "old.reddit.com": [".thing.link", ".thing.comment > .entry"],
    "instagram.com": ["article", "div[role='dialog'] ul li"],
    "threads.net": ["div[data-pressable-container='true']"],
    "threads.com": ["div[data-pressable-container='true']"],
    "facebook.com": ["div[role='article']", "div[data-pagelet^='FeedUnit']"],
    "linkedin.com": ["div.feed-shared-update-v2", "article"],
    "tiktok.com": ["div[data-e2e='recommend-list-item-container']", "div[data-e2e='search_top-item']", "div[data-e2e='comment-level-1']"],
    "google.com": ["div.MjjYud", "div.g", "g-inner-card", "div[data-news-cluster-id]", "div.mnr-c"],
    "news.google.com": ["article", "c-wiz article"],
    "bing.com": ["li.b_algo", "div.news-card"],
    "duckduckgo.com": ["article[data-testid='result']"],
    "tumblr.com": ["article"],
    "bsky.app": ["div[data-testid^='feedItem']", "div[data-testid^='postThreadItem']"],
    "discord.com": ["li[id^='chat-messages']"],
    "imdb.com": ["li.ipc-metadata-list-summary-item", "div.ipc-list-card", "section"]
  };

  // Fallback for any other site: block-level text elements, blurred individually
  const GENERIC = "h1, h2, h3, h4, h5, h6, p, li, blockquote, figcaption, td, dd, dt, summary, [role='article'], [role='listitem'], a[title], label";

  const STATE = {
    enabled: true,
    level: "balanced",
    customTerms: [],
    pausedSites: [],
    revealed: new WeakSet(),
    count: 0,
    customRx: null,
    selector: null
  };

  function siteKey() {
    if (SITE_CARDS[host]) return host;
    const k = Object.keys(SITE_CARDS).find((d) => host === d || host.endsWith("." + d));
    return k || null;
  }

  function buildSelector() {
    const k = siteKey();
    STATE.selector = k ? SITE_CARDS[k].join(", ") + ", " + GENERIC : GENERIC;
    STATE.cardSelector = k ? SITE_CARDS[k].join(", ") : null;
  }

  const SHIELD_SVG =
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2l8 3v6c0 5-3.4 9.4-8 11-4.6-1.6-8-6-8-11V5l8-3z"/><path d="M9 12l2 2 4-4"/></svg>';

  // Collect text (incl. aria-labels / alt / titles) but never our own overlay text
  function textOf(el) {
    let t = "";
    const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT, {
      acceptNode(n) {
        if (n.nodeType === 1) {
          if (n.classList.contains("dsb-overlay")) return NodeFilter.FILTER_REJECT;
          const tag = n.tagName;
          if (tag === "SCRIPT" || tag === "STYLE" || tag === "NOSCRIPT" || tag === "svg") return NodeFilter.FILTER_REJECT;
          return NodeFilter.FILTER_ACCEPT;
        }
        return NodeFilter.FILTER_ACCEPT;
      }
    });
    let n = walker.currentNode, guard = 0;
    while (n && guard++ < 4000 && t.length < 6000) {
      if (n.nodeType === 3) t += n.nodeValue + " ";
      else {
        const a = n.getAttribute("aria-label") || n.getAttribute("alt") || n.getAttribute("title");
        if (a) t += a + " ";
      }
      n = walker.nextNode();
    }
    return t;
  }

  function isInsideBlocked(el) {
    return !!(el.parentElement && el.parentElement.closest(".dsb-host"));
  }

  function block(el, term) {
    if (el.querySelector(":scope > .dsb-overlay")) return;
    el.classList.add("dsb-host");
    // Remove nested overlays so we don't stack them
    el.querySelectorAll(".dsb-host").forEach((n) => {
      n.classList.remove("dsb-host");
      n.querySelectorAll(":scope > .dsb-overlay").forEach((o) => o.remove());
    });

    const ov = document.createElement("div");
    ov.className = "dsb-overlay";
    const rect = el.getBoundingClientRect();
    if (rect.height && rect.height < 64) ov.classList.add("dsb-compact");
    ov.innerHTML =
      '<div class="dsb-title">' + SHIELD_SVG + "<span>Doomsday spoiler shielded</span></div>" +
      '<div class="dsb-sub">Matched “<b></b>” · click to reveal</div>';
    ov.querySelector("b").textContent = term;
    ov.title = "Doomsday Shield hid this (matched: " + term + "). Click to reveal.";

    const stop = (e) => { e.stopPropagation(); e.stopImmediatePropagation(); };
    ["pointerdown", "mousedown", "mouseup", "touchstart", "dblclick"].forEach((ev) => ov.addEventListener(ev, stop, true));
    ov.addEventListener("click", (e) => {
      e.preventDefault();
      stop(e);
      STATE.revealed.add(el);
      ov.remove();
      el.classList.remove("dsb-host");
      el.querySelectorAll("img.dsb-img-blur, video.dsb-img-blur").forEach((m) => m.classList.remove("dsb-img-blur"));
    }, true);

    el.appendChild(ov);
    // Also blur media inside (thumbnails can spoil even with the overlay translucent)
    el.querySelectorAll("img, video").forEach((m) => m.classList.add("dsb-img-blur"));
    STATE.count++;
    reportCount();
  }

  function unblockAll() {
    document.querySelectorAll(".dsb-overlay").forEach((o) => o.remove());
    document.querySelectorAll(".dsb-host").forEach((h) => h.classList.remove("dsb-host"));
    document.querySelectorAll(".dsb-img-blur").forEach((m) => m.classList.remove("dsb-img-blur"));
    document.querySelectorAll("[data-dsb-len]").forEach((n) => n.removeAttribute("data-dsb-len"));
    STATE.count = 0;
    reportCount();
  }

  function active() {
    return STATE.enabled && !STATE.pausedSites.includes(host);
  }

  function scan(rootNode) {
    if (!active() || !STATE.selector) return;
    const root = rootNode && rootNode.querySelectorAll ? rootNode : document;
    const nodes = [];
    if (root !== document && root.matches && root.matches(STATE.selector)) nodes.push(root);
    root.querySelectorAll(STATE.selector).forEach((n) => nodes.push(n));

    // Cards keep document order; generic elements go innermost-first so we blur the
    // smallest block that contains the spoiler, not its whole layout container.
    const cards = STATE.cardSelector ? nodes.filter((n) => n.matches(STATE.cardSelector)) : [];
    const cardSet = new Set(cards);
    const generic = nodes.filter((n) => !cardSet.has(n)).reverse();

    for (const el of cards.concat(generic)) {
      const isCard = cardSet.has(el);
      if (!isCard && el.querySelector(".dsb-host")) continue;
      if (STATE.revealed.has(el) || el.classList.contains("dsb-overlay") || el.closest(".dsb-overlay")) continue;
      if (el.classList.contains("dsb-host") || isInsideBlocked(el)) continue;
      // Generic elements that live inside a site card are handled by the card
      if (STATE.cardSelector && !el.matches(STATE.cardSelector) && el.closest(STATE.cardSelector)) continue;

      const txt = textOf(el);
      const len = String(txt.length);
      if (el.getAttribute("data-dsb-len") === len) continue; // unchanged since last check
      el.setAttribute("data-dsb-len", len);

      const term = classify(txt, STATE.level, STATE.customRx);
      if (term) block(el, term);
    }

    // Standalone images with spoiler alt text
    root.querySelectorAll("img[alt]:not(.dsb-img-blur)").forEach((img) => {
      if (img.closest(".dsb-host")) return;
      if (classify(img.alt, STATE.level, STATE.customRx)) img.classList.add("dsb-img-blur");
    });

    // Tab title
    if (classify(document.title, STATE.level, STATE.customRx) && !document.title.startsWith("🛡")) {
      document.title = "🛡 Spoiler shielded";
    }
  }

  // ---- Observe dynamic feeds (debounced) ----
  let pending = new Set();
  let timer = null;
  function queue(node) {
    pending.add(node);
    if (timer) return;
    timer = setTimeout(() => {
      timer = null;
      const batch = pending;
      pending = new Set();
      if (batch.size > 60) scan(document);
      else batch.forEach((n) => {
        const target = n.nodeType === 1 ? n : n.parentElement;
        if (!target || !target.isConnected) return;
        const card = STATE.cardSelector && target.closest(STATE.cardSelector);
        const blockEl = card || target.closest(GENERIC) || target;
        if (card) card.removeAttribute("data-dsb-len");
        scan(blockEl.parentElement || blockEl);
      });
    }, 180);
  }

  const mo = new MutationObserver((muts) => {
    if (!active()) return;
    for (const m of muts) {
      if (m.type === "characterData") queue(m.target);
      else m.addedNodes.forEach((n) => {
        if (n.nodeType === 1 && (n.classList.contains("dsb-overlay"))) return;
        if (n.nodeType === 1 || n.nodeType === 3) queue(n);
      });
    }
  });

  // ---- Badge count ----
  let reportTimer = null;
  function reportCount() {
    clearTimeout(reportTimer);
    reportTimer = setTimeout(() => {
      try { chrome.runtime.sendMessage({ type: "dsb-count", count: STATE.count }); } catch (_) {}
    }, 250);
  }

  // ---- Settings ----
  function applySettings(s) {
    const wasActive = active();
    STATE.enabled = s.enabled !== false;
    STATE.level = s.level || "balanced";
    STATE.customTerms = Array.isArray(s.customTerms) ? s.customTerms : [];
    STATE.pausedSites = Array.isArray(s.pausedSites) ? s.pausedSites : [];
    STATE.customRx = STATE.customTerms.length ? makeRegex(STATE.customTerms) : null;

    unblockAll();
    if (active()) {
      scan(document);
      mo.observe(document.documentElement, { childList: true, subtree: true, characterData: true });
    } else if (wasActive) {
      mo.disconnect();
    }
  }

  chrome.runtime.onMessage.addListener((msg, _sender, reply) => {
    if (msg && msg.type === "dsb-get-count") reply({ count: STATE.count, host, active: active() });
  });

  chrome.storage.onChanged.addListener((changes, area) => {
    if (area !== "sync") return;
    chrome.storage.sync.get(null, applySettings);
  });

  buildSelector();
  chrome.storage.sync.get(null, applySettings);
})();

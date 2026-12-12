// Doomsday Shield – popup
const RELEASE = new Date("2026-12-18T00:00:00"); // local midnight, release day
const HINTS = {
  light: "Only hides posts that mention the movie AND look spoilery (leaks, deaths, cameos, endings).",
  balanced: "Hides anything clearly about Avengers: Doomsday or Doctor Doom. Recommended.",
  strict: "Also hides cast & character names (Thor, Magneto, Fantastic Four…). Expect some over-blocking."
};

const $ = (id) => document.getElementById(id);
let settings = { enabled: true, level: "balanced", customTerms: [], pausedSites: [] };
let currentHost = null;
let tabId = null;

function save(patch) {
  settings = { ...settings, ...patch };
  chrome.storage.sync.set(patch);
  render();
}

function render() {
  $("enabled").checked = settings.enabled;
  document.body.classList.toggle("off", !settings.enabled);
  const paused = currentHost && settings.pausedSites.includes(currentHost);
  $("status").textContent = !settings.enabled ? "Protection off" : paused ? "Paused on this site" : "Protection on";

  document.querySelectorAll("#level button").forEach((b) => b.classList.toggle("on", b.dataset.v === settings.level));
  $("levelHint").textContent = HINTS[settings.level] || "";

  $("pauseSite").checked = !!paused;
  $("pauseSite").disabled = !currentHost;

  const chips = $("chips");
  chips.textContent = "";
  settings.customTerms.forEach((t) => {
    const c = document.createElement("span");
    c.className = "chip";
    c.textContent = t;
    const x = document.createElement("button");
    x.textContent = "×";
    x.title = "Remove";
    x.onclick = () => save({ customTerms: settings.customTerms.filter((v) => v !== t) });
    c.appendChild(x);
    chips.appendChild(c);
  });
}

function tickCountdown() {
  const ms = RELEASE - new Date();
  if (ms <= 0) {
    $("cdLabel").textContent = "Now in theaters — spoilers are everywhere";
    $("cdD").textContent = Math.floor(-ms / 864e5);
    $("cdH").parentElement.style.display = "none";
    $("cdM").parentElement.style.display = "none";
    $("cdD").nextElementSibling.textContent = "days out";
    return;
  }
  $("cdD").textContent = Math.floor(ms / 864e5);
  $("cdH").textContent = Math.floor((ms % 864e5) / 36e5);
  $("cdM").textContent = Math.floor((ms % 36e5) / 6e4);
}

async function init() {
  settings = { ...settings, ...(await chrome.storage.sync.get(null)) };

  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (tab && tab.url && /^https?:/.test(tab.url)) {
    currentHost = new URL(tab.url).hostname.replace(/^www\./, "");
    tabId = tab.id;
    $("siteName").textContent = currentHost;
    chrome.tabs.sendMessage(tabId, { type: "dsb-get-count" }, (res) => {
      if (chrome.runtime.lastError || !res) return;
      $("pageCount").textContent = res.count;
    });
  } else {
    $("siteName").textContent = "not a web page";
  }

  $("enabled").onchange = (e) => save({ enabled: e.target.checked });
  document.querySelectorAll("#level button").forEach((b) => (b.onclick = () => save({ level: b.dataset.v })));
  $("pauseSite").onchange = (e) => {
    if (!currentHost) return;
    const set = new Set(settings.pausedSites);
    e.target.checked ? set.add(currentHost) : set.delete(currentHost);
    save({ pausedSites: [...set] });
  };
  $("addForm").onsubmit = (e) => {
    e.preventDefault();
    const v = $("termInput").value.trim().toLowerCase();
    $("termInput").value = "";
    if (!v || settings.customTerms.includes(v)) return;
    save({ customTerms: [...settings.customTerms, v].slice(0, 100) });
  };
  $("watched").onclick = () => {
    save({ enabled: false });
    $("watched").textContent = "Enjoy the internet again 🎬";
  };

  render();
  tickCountdown();
  setInterval(tickCountdown, 30000);
}

init();

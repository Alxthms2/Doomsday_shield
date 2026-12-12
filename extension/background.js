// Doomsday Shield – background service worker: badge counts + defaults
const DEFAULTS = { enabled: true, level: "balanced", customTerms: [], pausedSites: [] };

chrome.runtime.onInstalled.addListener(async () => {
  const cur = await chrome.storage.sync.get(null);
  await chrome.storage.sync.set({ ...DEFAULTS, ...cur });
  chrome.action.setBadgeBackgroundColor({ color: "#16a34a" });
});

chrome.runtime.onMessage.addListener((msg, sender) => {
  if (msg && msg.type === "dsb-count" && sender.tab && sender.tab.id != null) {
    chrome.action.setBadgeBackgroundColor({ color: "#16a34a", tabId: sender.tab.id });
    chrome.action.setBadgeText({ text: msg.count ? String(Math.min(msg.count, 999)) : "", tabId: sender.tab.id });
  }
});

import {
  CANON_ARC_STAGES,
  CANON_SCENES,
  DEFAULT_GEMINI_MODEL,
  GEMINI_MODELS,
  NAKANO_SISTERS,
  OWNER_VIP_EMAIL,
  SEASON_EDITIONS,
  SEASON_PREFERENCES,
  baselineScoreFor,
  defaultProgressFor,
  findSisterById,
  normalizeModelId,
  orderedScenesForSeason,
  resolveSeasonEdition,
  topicsForSisterAndSeason,
} from "./canon.js";
import { createSeasonCanvasController } from "./seasons.js";
import { streamSisterReply, streamWelcomeGreeting } from "./gemini.js";
import {
  clearCloudConversation,
  clearFirebaseWebConfigOverride,
  deleteCloudBookmark,
  deleteCloudKeyProfile,
  FIREBASE_PROJECT_ID,
  getFirebaseWebConfig,
  initFirebaseAuthObserver,
  saveCloudBookmark,
  saveCloudKeyProfile,
  saveCloudMessage,
  saveCloudSisterState,
  saveFirebaseWebConfigOverride,
  selectCloudModel,
  selectCloudSeason,
  signInWithGoogleBrowser,
  signOutBrowser,
  subscribeUserCloudData,
  switchCloudKeyProfile,
} from "./cloud.js";

const LOCAL_STORAGE_KEY = "nakano_desktop_studio_v1";
const THEME_STORAGE_KEY = "nakano_desktop_theme_v1";
const REPO_OVERRIDE_KEY = "nakano_github_repo_v1";

const SEASON_ICONS = {
  SPRING: "🌸",
  SUMMER: "🎆",
  AUTUMN: "🍁",
  CHRISTMAS: "❄️",
};

function loadLocalStore() {
  const fresh = {
    profiles: [],
    activeProfileId: null,
    selectedModelId: DEFAULT_GEMINI_MODEL,
    seasonPreference: "AUTO",
    sisterStates: Object.fromEntries(NAKANO_SISTERS.map((s) => [s.id, defaultProgressFor(s.id)])),
    bookmarks: [],
    allHistories: Object.fromEntries(NAKANO_SISTERS.map((s) => [s.id, []])),
  };
  try {
    const raw = localStorage.getItem(LOCAL_STORAGE_KEY);
    if (!raw) return fresh;
    const parsed = JSON.parse(raw);
    return {
      ...fresh,
      ...parsed,
      sisterStates: { ...fresh.sisterStates, ...(parsed.sisterStates || {}) },
      allHistories: { ...fresh.allHistories, ...(parsed.allHistories || {}) },
    };
  } catch (_) {
    return fresh;
  }
}

function saveLocalStore(localData) {
  try {
    localStorage.setItem(LOCAL_STORAGE_KEY, JSON.stringify(localData));
  } catch (_) {
    // ignore storage quota errors
  }
}

function detectGitHubRepoSlug() {
  const saved = localStorage.getItem(REPO_OVERRIDE_KEY);
  if (saved && saved.includes("/")) return saved;
  const host = window.location.hostname || "";
  const pathParts = window.location.pathname.split("/").filter(Boolean);
  if (host.endsWith(".github.io")) {
    const owner = host.replace(/\.github\.io$/, "");
    const repo = pathParts[0] || `${owner}.github.io`;
    return `${owner}/${repo}`;
  }
  return "";
}

const state = {
  isDark: false,
  selectedSisterId: "MIKU",
  inspectorTab: "dossier", // "dossier" | "history" | "bookmarks"
  inspectedHistorySisterId: null,
  editingProfileId: null,

  user: null,
  cloudUnsub: null,
  authError: null,
  syncError: null,
  localData: loadLocalStore(),

  // Cloud hydrated mirrors
  cloudSettings: null,
  cloudProfiles: [],
  cloudSisterStates: Object.fromEntries(NAKANO_SISTERS.map((s) => [s.id, defaultProgressFor(s.id)])),
  cloudBookmarks: [],
  cloudHistories: Object.fromEntries(NAKANO_SISTERS.map((s) => [s.id, []])),

  // Ephemeral UI / streaming state
  welcomeCache: {},
  welcomeStatus: "idle", // "idle" | "needs_key" | "loading" | "streaming" | "ready" | "error"
  welcomeText: "",
  welcomeError: "",
  welcomeAbort: null,

  replyStatus: "idle", // "idle" | "waiting" | "streaming" | "error"
  pendingPrompt: "",
  streamingReply: "",
  replyError: "",
  replyAbort: null,

  loreIndexMap: {},
  loreTimer: null,
  toastTimer: null,

  apkRelease: null,
  apkLoading: false,
  apkError: "",
};

const dom = {
  rail: document.getElementById("penthouse-rail"),
  railList: document.getElementById("sister-rail-list"),
  railSeasonIcon: document.getElementById("rail-season-icon"),
  railSeasonLabel: document.getElementById("rail-season-label"),
  railAccountLabel: document.getElementById("rail-account-label"),
  themeToggleBtn: document.getElementById("theme-toggle-btn"),
  themeToggleIcon: document.getElementById("theme-toggle-icon"),
  themeToggleText: document.getElementById("theme-toggle-text"),

  backdrop: document.getElementById("drawer-backdrop"),
  mobileDrawerBtn: document.getElementById("mobile-drawer-btn"),
  mobileInspectorBtn: document.getElementById("mobile-inspector-btn"),
  closeInspectorBtn: document.getElementById("close-inspector-btn"),
  inspectorPanel: document.getElementById("inspector-panel"),
  inspectorBody: document.getElementById("inspector-body"),
  inspectorTabHistory: document.getElementById("inspector-tab-history"),
  inspectorTabBookmarks: document.getElementById("inspector-tab-bookmarks"),

  headerSisterAvatar: document.getElementById("header-sister-avatar"),
  headerSisterName: document.getElementById("header-sister-name"),
  headerSeasonKicker: document.getElementById("header-season-kicker"),
  headerSyncStatus: document.getElementById("header-sync-status"),
  headerApkBtn: document.getElementById("header-apk-btn"),
  headerApkLabel: document.getElementById("header-apk-label"),
  headerSeasonBtn: document.getElementById("header-season-btn"),
  headerSeasonIcon: document.getElementById("header-season-icon"),
  headerSeasonLabel: document.getElementById("header-season-label"),
  headerAccountBtn: document.getElementById("header-account-btn"),
  headerAccountDot: document.getElementById("header-account-dot"),
  headerAccountLabel: document.getElementById("header-account-label"),

  lorePill: document.getElementById("lore-pill"),
  lorePillAvatar: document.getElementById("lore-pill-avatar"),
  lorePillHeader: document.getElementById("lore-pill-header"),
  lorePillText: document.getElementById("lore-pill-text"),
  lorePillDossierBtn: document.getElementById("lore-pill-dossier-btn"),
  lorePillCloseBtn: document.getElementById("lore-pill-close-btn"),

  stageViewport: document.getElementById("stage-viewport"),
  stageStream: document.getElementById("stage-stream"),
  spotlightKanji: document.getElementById("spotlight-kanji"),
  spotlightAvatar: document.getElementById("spotlight-avatar"),
  spotlightName: document.getElementById("spotlight-name"),
  spotlightTrustPill: document.getElementById("spotlight-trust-pill"),
  spotlightArchetype: document.getElementById("spotlight-archetype"),
  spotlightLoreTags: document.getElementById("spotlight-lore-tags"),
  prevSisterBtn: document.getElementById("prev-sister-btn"),
  nextSisterBtn: document.getElementById("next-sister-btn"),
  sceneStrip: document.getElementById("scene-strip"),

  welcomeLabel: document.getElementById("welcome-label"),
  welcomeBookmarkBtn: document.getElementById("welcome-bookmark-btn"),
  welcomeRefreshBtn: document.getElementById("welcome-refresh-btn"),
  welcomeBody: document.getElementById("welcome-body"),
  threadDivider: document.getElementById("thread-divider"),
  chatMessages: document.getElementById("chat-messages"),

  topicStrip: document.getElementById("topic-strip"),
  chatInput: document.getElementById("chat-input"),
  sendBtn: document.getElementById("send-btn"),

  accountModal: document.getElementById("account-modal"),
  accountModalBody: document.getElementById("account-modal-body"),
  seasonModal: document.getElementById("season-modal"),
  seasonModalBody: document.getElementById("season-modal-body"),
  apkModal: document.getElementById("apk-modal"),
  apkModalBody: document.getElementById("apk-modal-body"),
  toastBar: document.getElementById("toast-bar"),
};

const seasonCanvas = createSeasonCanvasController(document.getElementById("season-canvas"));

// Helpers to access active cloud vs local data cleanly
function isSignedIn() {
  return Boolean(state.user && state.user.uid);
}

function getProfiles() {
  return isSignedIn() ? state.cloudProfiles : state.localData.profiles;
}

function getActiveProfile() {
  const profiles = getProfiles();
  const activeId = isSignedIn()
    ? state.cloudSettings?.activeKeyProfileId
    : state.localData.activeProfileId;
  return profiles.find((p) => p.id === activeId) || profiles[0] || null;
}

function getSelectedModelId() {
  const raw = isSignedIn()
    ? state.cloudSettings?.selectedModelId || state.localData.selectedModelId
    : state.localData.selectedModelId;
  // Preserve VIP Pro override locally if owner/user upgraded to 2.5-pro
  if (raw === "gemini-2.5-pro" || state.localData.selectedModelId === "gemini-2.5-pro") {
    return "gemini-2.5-pro";
  }
  return normalizeModelId(raw);
}

function getSeasonPreference() {
  return isSignedIn()
    ? state.cloudSettings?.seasonPreference || "AUTO"
    : state.localData.seasonPreference || "AUTO";
}

function getResolvedSeason() {
  return resolveSeasonEdition(getSeasonPreference());
}

function getSisterStates() {
  return isSignedIn() ? state.cloudSisterStates : state.localData.sisterStates;
}

function getActiveSisterState(sisterId = state.selectedSisterId) {
  return getSisterStates()[sisterId] || defaultProgressFor(sisterId);
}

function getBookmarks() {
  return isSignedIn() ? state.cloudBookmarks : state.localData.bookmarks;
}

function getAllHistories() {
  return isSignedIn() ? state.cloudHistories : state.localData.allHistories;
}

function getSelectedHistory() {
  return getAllHistories()[state.selectedSisterId] || [];
}

function showToast(msg) {
  dom.toastBar.textContent = msg;
  dom.toastBar.classList.remove("hidden");
  clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => {
    dom.toastBar.classList.add("hidden");
  }, 3200);
}

function escapeHtml(str) {
  return String(str)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

function formatTimestamp(ts) {
  if (!ts) return "";
  let date = null;
  if (typeof ts.toDate === "function") date = ts.toDate();
  else if (typeof ts === "number") date = new Date(ts);
  else if (ts?.seconds) date = new Date(ts.seconds * 1000);
  if (!date || Number.isNaN(date.getTime())) return "";
  const now = new Date();
  const sameDay =
    now.getFullYear() === date.getFullYear() &&
    now.getMonth() === date.getMonth() &&
    now.getDate() === date.getDate();
  return sameDay
    ? date.toLocaleTimeString([], { hour: "numeric", minute: "2-digit" })
    : date.toLocaleDateString([], { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
}

function applyThemeTokens() {
  const sister = findSisterById(state.selectedSisterId);
  const season = getResolvedSeason();
  document.documentElement.setAttribute("data-theme", state.isDark ? "dark" : "light");
  document.documentElement.style.setProperty("--sister-accent", sister.accent);
  document.documentElement.style.setProperty("--sister-soft", state.isDark ? sister.softDark : sister.softLight);
  document.documentElement.style.setProperty("--season-accent", season.accent);
  seasonCanvas.update(season.id, state.isDark);

  dom.themeToggleIcon.textContent = state.isDark ? "☀️" : "🌙";
  dom.themeToggleText.textContent = state.isDark ? "Silk Pearl Light" : "Midnight Mode";
}

function renderRail() {
  const allHistories = getAllHistories();
  dom.railList.innerHTML = NAKANO_SISTERS.map((sister) => {
    const active = sister.id === state.selectedSisterId;
    const count = (allHistories[sister.id] || []).length;
    const soft = state.isDark ? sister.softDark : sister.softLight;
    return `
      <button
        class="rail-sister-card ${active ? "active" : ""}"
        style="--card-accent:${sister.accent}; --card-soft:${soft};"
        data-select-sister="${sister.id}"
        type="button"
      >
        <img class="rail-sister-avatar" src="${sister.avatar}" alt="${escapeHtml(sister.fullName)}" />
        <div class="rail-sister-meta">
          <div class="rail-sister-top">
            <span class="order-badge">${sister.orderNumber}</span>
            <span class="rail-sister-name">${escapeHtml(sister.fullName)}</span>
          </div>
          <div class="rail-sister-sub">${escapeHtml(sister.japaneseName)} • ${escapeHtml(sister.studySpecialty)}</div>
        </div>
        ${count > 0 ? `<span class="msg-count-pill">${count}</span>` : ""}
      </button>
    `;
  }).join("");

  const season = getResolvedSeason();
  dom.railSeasonIcon.textContent = SEASON_ICONS[season.id] || "🌸";
  dom.railSeasonLabel.textContent = `Seasonal Edition • ${season.label}`;
  dom.railAccountLabel.textContent = isSignedIn()
    ? state.user.displayName || state.user.email || "Google Account"
    : "Account, Tiers & Keys";
}

function renderHeader() {
  const sister = findSisterById(state.selectedSisterId);
  const season = getResolvedSeason();
  const activeKey = getActiveProfile();

  dom.headerSisterAvatar.src = sister.avatar;
  dom.headerSisterName.textContent = `${sister.orderNumber} • ${sister.firstName}`;
  dom.headerSeasonIcon.textContent = SEASON_ICONS[season.id] || "🌸";
  dom.headerSeasonLabel.textContent = season.label;
  dom.headerSeasonKicker.textContent = `${season.label.toUpperCase()} EDITION • ${getSelectedModelId().toUpperCase()}`;

  if (isSignedIn()) {
    dom.headerSyncStatus.textContent = `Cloud Synced • ${state.user.email || "Google Account"}`;
    dom.headerAccountLabel.textContent = activeKey ? activeKey.label : state.user.displayName || "Synced";
  } else {
    dom.headerSyncStatus.textContent = activeKey
      ? `Browser Local • ${activeKey.label}`
      : "Browser Local • Add API Key or Sign In";
    dom.headerAccountLabel.textContent = activeKey ? activeKey.label : "Sign In / Keys";
  }

  dom.headerAccountDot.classList.toggle("ready", Boolean(activeKey?.apiKey));

  if (state.apkRelease?.tag_name) {
    dom.headerApkLabel.textContent = `APK ${state.apkRelease.tag_name}`;
  } else {
    dom.headerApkLabel.textContent = "Android APK";
  }
}

function renderSpotlightAndScenes() {
  const sister = findSisterById(state.selectedSisterId);
  const sisterState = getActiveSisterState(sister.id);
  const arc = CANON_ARC_STAGES.find((a) => a.id === sisterState.arcStage) || CANON_ARC_STAGES[0];
  const season = getResolvedSeason();
  const scenes = orderedScenesForSeason(season.id);

  dom.spotlightKanji.textContent = sister.japaneseName.slice(-2);
  dom.spotlightAvatar.src = sister.avatar;
  dom.spotlightAvatar.alt = sister.fullName;
  dom.spotlightName.textContent = sister.fullName;
  dom.spotlightTrustPill.textContent = `${sisterState.affinityScore ?? 35}%`;
  dom.spotlightArchetype.textContent = `${sister.archetype} • ${arc.label}`;
  dom.spotlightLoreTags.textContent = [
    `${sister.heightCm} • ${sister.birthday}`,
    sister.studySpecialty,
    sister.favoriteFood,
    sister.futureCareer.split("(")[0].trim(),
  ].join("  ·  ");

  dom.sceneStrip.innerHTML = scenes
    .map((sc) => {
      const active = (sisterState.selectedScene || "PENTHOUSE_STUDY") === sc.id;
      return `
        <button class="scene-chip ${active ? "active" : ""}" data-select-scene="${sc.id}" type="button">
          ${escapeHtml(sc.shortLabel)}
        </button>
      `;
    })
    .join("");
}

function renderWelcome() {
  const sister = findSisterById(state.selectedSisterId);
  const sisterState = getActiveSisterState(sister.id);
  const scene = CANON_SCENES.find((s) => s.id === sisterState.selectedScene) || CANON_SCENES[0];
  const activeKey = getActiveProfile();

  dom.welcomeLabel.textContent = `${scene.shortLabel.toUpperCase()} • ${sister.firstName.toUpperCase()}`;

  const bookmarks = getBookmarks();
  const isBookmarked =
    state.welcomeStatus === "ready" &&
    bookmarks.some((b) => b.sisterId === sister.id && (b.quoteText || "").trim() === state.welcomeText.trim());
  dom.welcomeBookmarkBtn.textContent = isBookmarked ? "★" : "☆";
  dom.welcomeBookmarkBtn.classList.toggle("hidden", state.welcomeStatus !== "ready" || !state.welcomeText);
  dom.welcomeRefreshBtn.classList.toggle("hidden", !activeKey);

  if (!activeKey) {
    dom.welcomeBody.innerHTML = `
      <div>${escapeHtml(sister.greetingMessage)}</div>
      <div class="welcome-key-cta">
        <button class="primary-pill-btn" data-open-account="1" type="button">🔑 Add Gemini API Key</button>
        ${
          !isSignedIn()
            ? `<button class="outline-pill-btn" data-google-signin="1" type="button">Continue with Google</button>`
            : ""
        }
      </div>
    `;
    return;
  }

  if (state.welcomeStatus === "loading") {
    dom.welcomeBody.innerHTML = `<div class="thinking-dots"><span></span><span></span><span></span></div>`;
  } else if (state.welcomeStatus === "error") {
    dom.welcomeBody.innerHTML = `
      <div class="error-banner">
        <span>${escapeHtml(state.welcomeError || "Couldn't load greeting.")}</span>
        <button class="outline-pill-btn" data-retry-welcome="1" type="button">Retry</button>
      </div>
    `;
  } else {
    dom.welcomeBody.textContent = state.welcomeText || sister.greetingMessage;
  }
}

function renderMessages() {
  const sister = findSisterById(state.selectedSisterId);
  const messages = getSelectedHistory();
  const bookmarks = getBookmarks();
  const hasStream = state.replyStatus !== "idle";
  dom.threadDivider.classList.toggle("hidden", messages.length === 0 && !hasStream);

  let html = messages
    .map((m) => {
      const fromUser = m.isFromUser || m.senderRole === "user";
      if (fromUser) {
        return `<div class="msg-row-user"><div class="bubble-user">${escapeHtml(m.text)}</div></div>`;
      }
      const isBooked = bookmarks.some(
        (b) => b.sisterId === sister.id && (b.quoteText || "").trim() === (m.text || "").trim()
      );
      return `
        <div class="msg-row-sister">
          <img class="bubble-sister-avatar" src="${sister.avatar}" alt="${escapeHtml(sister.firstName)}" />
          <div class="bubble-sister">
            <div class="bubble-sister-text">${escapeHtml(m.text)}</div>
            <button class="mini-icon-btn" data-toggle-bookmark="${encodeURIComponent(m.text)}" title="Bookmark quote" type="button">
              ${isBooked ? "★" : "☆"}
            </button>
          </div>
        </div>
      `;
    })
    .join("");

  if (state.replyStatus === "waiting") {
    html += `
      <div class="msg-row-user"><div class="bubble-user">${escapeHtml(state.pendingPrompt)}</div></div>
      <div class="msg-row-sister">
        <img class="bubble-sister-avatar" src="${sister.avatar}" alt="" />
        <div class="bubble-sister"><div class="thinking-dots"><span></span><span></span><span></span></div></div>
      </div>
    `;
  } else if (state.replyStatus === "streaming") {
    html += `
      <div class="msg-row-user"><div class="bubble-user">${escapeHtml(state.pendingPrompt)}</div></div>
      <div class="msg-row-sister">
        <img class="bubble-sister-avatar" src="${sister.avatar}" alt="" />
        <div class="bubble-sister"><div class="bubble-sister-text">${escapeHtml(state.streamingReply)}</div></div>
      </div>
    `;
  } else if (state.replyStatus === "error") {
    html += `
      <div class="msg-row-user"><div class="bubble-user">${escapeHtml(state.pendingPrompt)}</div></div>
      <div class="error-banner">
        <span>${escapeHtml(state.replyError)}</span>
        <div style="display:flex;gap:6px;">
          <button class="outline-pill-btn" data-dismiss-reply-error="1" type="button">Dismiss</button>
          <button class="primary-pill-btn" data-retry-reply="1" type="button">Retry</button>
        </div>
      </div>
    `;
  }

  dom.chatMessages.innerHTML = html;
}

function renderComposer() {
  const sister = findSisterById(state.selectedSisterId);
  const season = getResolvedSeason();
  const activeKey = getActiveProfile();
  const busy = state.replyStatus === "waiting" || state.replyStatus === "streaming";
  const topics = topicsForSisterAndSeason(sister, season.id);

  dom.topicStrip.innerHTML = topics
    .map(
      (t) =>
        `<button class="topic-chip" data-topic="${escapeHtml(t)}" ${
          !activeKey || busy ? "disabled" : ""
        } type="button">${escapeHtml(t)}</button>`
    )
    .join("");

  dom.chatInput.placeholder = activeKey
    ? `Say something to ${sister.firstName}… (Enter to send, Shift+Enter for new line)`
    : `Add a Gemini API key to talk with ${sister.firstName}…`;
  dom.sendBtn.disabled = busy;
}

function renderInspector() {
  const allHistories = getAllHistories();
  const bookmarks = getBookmarks();
  const totalMsgs = Object.values(allHistories).reduce((acc, list) => acc + list.length, 0);

  dom.inspectorTabHistory.textContent = `Chats (${totalMsgs})`;
  dom.inspectorTabBookmarks.textContent = `Bookmarks (${bookmarks.length})`;

  document.querySelectorAll(".inspector-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.tab === state.inspectorTab);
  });

  if (state.inspectorTab === "dossier") {
    const sister = findSisterById(state.selectedSisterId);
    const sisterState = getActiveSisterState(sister.id);
    const affinity = sisterState.affinityScore ?? 35;
    const arc = CANON_ARC_STAGES.find((a) => a.id === sisterState.arcStage) || CANON_ARC_STAGES[0];

    dom.inspectorBody.innerHTML = `
      <div class="dossier-hero">
        <span class="order-badge">QUINTUPLET #${sister.orderNumber} • ${escapeHtml(sister.japaneseName)}</span>
        <img class="dossier-hero-avatar" src="${sister.avatar}" alt="${escapeHtml(sister.fullName)}" />
        <div style="font-family:var(--font-display);font-size:20px;font-weight:700;">${escapeHtml(sister.fullName)}</div>
        <div style="font-size:12.5px;font-weight:700;color:var(--sister-accent);margin-top:2px;">${escapeHtml(sister.archetype)}</div>
        <div class="bento-vitals">
          <div class="vital-pill"><div class="vital-k">BIRTHDAY</div><div class="vital-v">${escapeHtml(sister.birthday)}</div></div>
          <div class="vital-pill"><div class="vital-k">HEIGHT</div><div class="vital-v">${escapeHtml(sister.heightCm)}</div></div>
          <div class="vital-pill"><div class="vital-k">BLOOD</div><div class="vital-v">${escapeHtml(sister.bloodType)}</div></div>
        </div>
        <div style="font-size:12.5px;color:var(--on-surface-variant);margin-top:10px;line-height:1.45;">${escapeHtml(sister.tagline)}</div>
      </div>

      <div class="stat-grid-2">
        <div class="stat-tile"><div class="stat-tile-label">Best Subject</div><div class="stat-tile-value">${escapeHtml(sister.studySpecialty)}</div></div>
        <div class="stat-tile"><div class="stat-tile-label">Struggles With</div><div class="stat-tile-value">${escapeHtml(sister.weakSubject)}</div></div>
        <div class="stat-tile"><div class="stat-tile-label">Favorite Food &amp; Drink</div><div class="stat-tile-value">${escapeHtml(sister.favoriteFood)} • ${escapeHtml(sister.favoriteDrink)}</div></div>
        <div class="stat-tile"><div class="stat-tile-label">Dislikes</div><div class="stat-tile-value">${escapeHtml(sister.dislikedFood)}</div></div>
        <div class="stat-tile"><div class="stat-tile-label">Spirit Motif</div><div class="stat-tile-value">${escapeHtml(sister.spiritAnimal)}</div></div>
        <div class="stat-tile"><div class="stat-tile-label">Future Path</div><div class="stat-tile-value">${escapeHtml(sister.futureCareer)}</div></div>
      </div>

      <div class="stat-tile">
        <div class="stat-tile-label">Signature Look &amp; Hobbies</div>
        <div class="stat-tile-value">${escapeHtml(sister.signatureMotif)} — ${escapeHtml(sister.hobbies)}</div>
      </div>

      <div class="stat-tile">
        <div class="stat-tile-label">Voice &amp; Mannerisms</div>
        <div class="stat-tile-value">${escapeHtml(sister.speechStyle)}<br/><br/>${escapeHtml(sister.personalityNote)}</div>
      </div>

      <div class="arc-box">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <strong style="font-size:13.5px;">Canon Arc &amp; Trust</strong>
          <strong style="font-size:13px;color:var(--sister-accent);">Trust ${affinity}%</strong>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${affinity}%"></div></div>
        <div style="font-size:12px;color:var(--on-surface-variant);line-height:1.45;">${escapeHtml(arc.promptGuidance)}</div>
        <div class="arc-chip-row">
          ${CANON_ARC_STAGES.map(
            (st) => `
              <button class="scene-chip ${st.id === arc.id ? "active" : ""}" data-select-arc="${st.id}" type="button">
                ${escapeHtml(st.label)}
              </button>
            `
          ).join("")}
        </div>
        <button class="outline-pill-btn" data-reset-arc="1" style="justify-content:center;" type="button">↻ Reset to Canon Start</button>
      </div>
    `;
    return;
  }

  if (state.inspectorTab === "history") {
    const inspectedId = state.inspectedHistorySisterId;
    if (!inspectedId) {
      const sorted = [...NAKANO_SISTERS].sort((a, b) => {
        const ma = allHistories[a.id] || [];
        const mb = allHistories[b.id] || [];
        if ((ma.length > 0) !== (mb.length > 0)) return mb.length > 0 ? 1 : -1;
        const ta = ma[ma.length - 1]?.createdAt?.seconds || ma[ma.length - 1]?.createdAt || 0;
        const tb = mb[mb.length - 1]?.createdAt?.seconds || mb[mb.length - 1]?.createdAt || 0;
        if (tb !== ta) return tb - ta;
        if (a.id === state.selectedSisterId) return -1;
        if (b.id === state.selectedSisterId) return 1;
        return a.orderNumber.localeCompare(b.orderNumber);
      });

      dom.inspectorBody.innerHTML = sorted
        .map((item) => {
          const msgs = allHistories[item.id] || [];
          const last = msgs[msgs.length - 1];
          const isCurrent = item.id === state.selectedSisterId;
          const soft = state.isDark ? item.softDark : item.softLight;
          const preview = last
            ? `${last.isFromUser || last.senderRole === "user" ? "You" : item.firstName}: ${last.text}`
            : `No messages with ${item.firstName} yet. Click to inspect or chat.`;
          return `
            <div
              class="history-chat-card ${isCurrent ? "current" : ""}"
              style="--card-accent:${item.accent};--card-soft:${soft};flex-direction:column;"
              data-inspect-chat="${item.id}"
            >
              <div style="display:flex;gap:10px;align-items:center;">
                <img class="rail-sister-avatar" src="${item.avatar}" alt="${escapeHtml(item.fullName)}" />
                <div style="flex:1;min-width:0;">
                  <div style="display:flex;align-items:center;gap:6px;">
                    <span class="order-badge">${item.orderNumber}</span>
                    <strong style="font-size:13.5px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escapeHtml(item.fullName)}</strong>
                    ${isCurrent ? `<span class="order-badge" style="background:var(--card-accent);color:#fff;">Current</span>` : ""}
                  </div>
                  <div style="font-size:11px;color:var(--on-surface-variant);margin-top:2px;">
                    ${msgs.length} msgs ${last ? `• ${escapeHtml(formatTimestamp(last.createdAt))}` : ""}
                  </div>
                </div>
                <button class="lore-pill-cta" style="background:color-mix(in srgb, ${item.accent} 16%, transparent);color:${item.accent};" data-jump-chat="${item.id}" type="button">Open ›</button>
              </div>
              <div style="font-size:12px;color:${last ? "var(--on-surface)" : "var(--on-surface-variant)"};font-style:${last ? "normal" : "italic"};display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">
                ${escapeHtml(preview)}
              </div>
            </div>
          `;
        })
        .join("");
      return;
    }

    const sister = findSisterById(inspectedId);
    const thread = allHistories[inspectedId] || [];
    dom.inspectorBody.innerHTML = `
      <div class="history-thread-header">
        <button class="mini-icon-btn" data-back-history="1" title="Back to all chats" type="button">←</button>
        <img class="mini-avatar" src="${sister.avatar}" alt="" />
        <div style="flex:1;min-width:0;">
          <div style="font-size:13.5px;font-weight:700;">${escapeHtml(sister.fullName)}</div>
          <div style="font-size:11px;color:var(--sister-accent);">${thread.length} messages</div>
        </div>
        <button class="primary-pill-btn" style="padding:6px 12px;font-size:12px;background:${sister.accent};" data-jump-chat="${sister.id}" type="button">Open Chat</button>
        ${
          thread.length > 0
            ? `<button class="mini-icon-btn" data-clear-chat="${sister.id}" title="Clear this chat" type="button">🗑</button>`
            : ""
        }
      </div>
      <div class="history-thread-list">
        ${
          thread.length === 0
            ? `<div class="panel-card" style="text-align:center;padding:24px;">
                <div style="font-size:13px;color:var(--on-surface-variant);">No messages with ${escapeHtml(sister.firstName)} yet.</div>
                <button class="primary-pill-btn" style="margin:8px auto 0;background:${sister.accent};" data-jump-chat="${sister.id}" type="button">Chat with ${escapeHtml(sister.firstName)}</button>
              </div>`
            : thread
                .map((m) => {
                  const isUser = m.isFromUser || m.senderRole === "user";
                  const time = formatTimestamp(m.createdAt);
                  if (isUser) {
                    return `
                      <div style="display:flex;flex-direction:column;align-items:flex-end;gap:2px;">
                        <div class="bubble-user" style="background:${sister.accent};max-width:90%;font-size:13px;padding:9px 13px;">${escapeHtml(m.text)}</div>
                        ${time ? `<span style="font-size:10px;color:var(--on-surface-variant);">${escapeHtml(time)}</span>` : ""}
                      </div>
                    `;
                  }
                  return `
                    <div style="display:flex;gap:8px;align-items:flex-start;">
                      <img class="mini-avatar" src="${sister.avatar}" alt="" />
                      <div style="flex:1;">
                        <div class="bubble-sister" style="max-width:100%;font-size:13px;padding:9px 12px;">${escapeHtml(m.text)}</div>
                        ${time ? `<div style="font-size:10px;color:var(--on-surface-variant);margin-top:2px;">${escapeHtml(sister.firstName)} • ${escapeHtml(time)}</div>` : ""}
                      </div>
                    </div>
                  `;
                })
                .join("")
        }
      </div>
    `;
    return;
  }

  // Bookmarks tab
  if (bookmarks.length === 0) {
    dom.inspectorBody.innerHTML = `
      <div class="panel-card">
        <div style="font-size:13px;color:var(--on-surface-variant);line-height:1.5;">
          No bookmarked quotes yet. Click the ☆ star icon on any welcome or sister reply to save it here.
        </div>
      </div>
    `;
  } else {
    dom.inspectorBody.innerHTML = bookmarks
      .map((b) => {
        const s = findSisterById(b.sisterId);
        const sc = CANON_SCENES.find((x) => x.id === b.sceneId)?.shortLabel || "Scene";
        const arc = CANON_ARC_STAGES.find((x) => x.id === b.arcStage)?.label || "Canon";
        return `
          <div class="panel-card" style="border-color:color-mix(in srgb, ${s.accent} 32%, transparent);">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
              <span style="font-size:11.5px;font-weight:700;color:${s.accent};">★ ${escapeHtml(s.firstName)} • ${escapeHtml(sc)} • ${escapeHtml(arc)}</span>
              <button class="mini-icon-btn" data-delete-bookmark="${escapeHtml(b.id)}" title="Remove bookmark" type="button">✕</button>
            </div>
            <div style="font-size:13px;line-height:1.5;">${escapeHtml(b.quoteText)}</div>
          </div>
        `;
      })
      .join("");
  }
}

function renderAccountModal() {
  const signedIn = isSignedIn();
  const profiles = getProfiles();
  const activeProfile = getActiveProfile();
  const modelId = getSelectedModelId();
  const email = state.user?.email || "";
  const isOwner = email.toLowerCase().trim() === OWNER_VIP_EMAIL;
  const isFree = !isOwner && modelId === "gemini-2.0-flash-lite";
  const isSupporter = !isOwner && modelId === "gemini-2.5-flash";

  let tierLabel = "Free Tier (Flash-Lite)";
  let tierDesc = "Using Gemini 2.0 Flash-Lite. Upgrade to Pro to unlock Gemini 2.5 Flash.";
  if (isOwner || modelId === "gemini-2.5-pro") {
    tierLabel = "Legendary VIP Pro Tier";
    tierDesc = isOwner
      ? "Owner Account: Full unrestricted access to all Gemini models and VIP privileges."
      : "Legendary VIP Pro active. Enjoy Gemini 2.5 Pro.";
  } else if (isSupporter) {
    tierLabel = "Supporter Pro Tier";
    tierDesc = "Supporter Pro active (Gemini 2.5 Flash). Upgrade to VIP for Gemini 2.5 Pro.";
  }

  const editing = profiles.find((p) => p.id === state.editingProfileId) || null;
  const fbCfg = getFirebaseWebConfig();

  dom.accountModalBody.innerHTML = `
    <div class="panel-card">
      ${
        signedIn
          ? `
        <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;">
          <div>
            <div style="font-size:11.5px;color:var(--on-surface-variant);font-weight:700;">SIGNED IN WITH GOOGLE</div>
            <div style="font-weight:700;font-size:15px;">${escapeHtml(state.user.displayName || "Futaro Uesugi")}</div>
            <div style="font-size:12.5px;color:var(--on-surface-variant);">${escapeHtml(email)}</div>
          </div>
          <button class="outline-pill-btn" data-google-signout="1" type="button">Sign out</button>
        </div>`
          : `
        <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;">
          <div style="flex:1;min-width:200px;">
            <div style="font-weight:700;font-size:14.5px;">Sync with your Android App</div>
            <div style="font-size:12.5px;color:var(--on-surface-variant);margin-top:2px;">Sign in with Google to sync chats, bookmarks, API keys, and trust scores across devices.</div>
          </div>
          <button class="primary-pill-btn" data-google-signin="1" type="button">Continue with Google</button>
        </div>`
      }
      ${
        state.authError
          ? `<div class="error-banner" style="margin-top:6px;"><span>${escapeHtml(state.authError)}</span></div>`
          : ""
      }
    </div>

    <div class="panel-card" style="border-color:color-mix(in srgb, var(--sister-accent) 40%, transparent);">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;">
        <div>
          <div style="font-size:11.5px;color:var(--on-surface-variant);font-weight:700;">SUBSCRIPTION TIER</div>
          <div style="font-size:15px;font-weight:700;color:${isOwner || modelId === "gemini-2.5-pro" ? "#F59E0B" : "var(--sister-accent)"};">${escapeHtml(tierLabel)}</div>
        </div>
        ${
          isFree
            ? `<button class="primary-pill-btn" data-upgrade-model="gemini-2.5-flash" type="button">✨ Go Pro</button>`
            : isSupporter
              ? `<button class="primary-pill-btn" style="background:#F59E0B;color:#000;" data-upgrade-model="gemini-2.5-pro" type="button">👑 Go VIP</button>`
              : ""
        }
      </div>
      <div style="font-size:12.5px;color:var(--on-surface-variant);">${escapeHtml(tierDesc)}</div>
    </div>

    <div class="panel-card">
      <div style="font-weight:700;font-size:14px;">Gemini Model Selection</div>
      <div style="display:flex;flex-wrap:wrap;gap:8px;">
        ${GEMINI_MODELS.map(
          (m) => `
            <button class="scene-chip ${modelId === m.id ? "active" : ""}" data-select-model="${m.id}" type="button">
              ${escapeHtml(m.label)} (${escapeHtml(m.tierLabel)})
            </button>
          `
        ).join("")}
      </div>
    </div>

    <div class="panel-card">
      <div style="font-weight:700;font-size:14px;">Saved Google AI Studio API Key Profiles (${profiles.length})</div>
      ${
        profiles.length === 0
          ? `<div style="font-size:12.5px;color:var(--on-surface-variant);">No key profiles yet. Add your Google AI Studio key below (saved ${signedIn ? "to your Firestore cloud account" : "in this browser"}).</div>`
          : profiles
              .map((p) => {
                const active = activeProfile?.id === p.id;
                const masked = p.apiKey?.length > 10 ? `${p.apiKey.slice(0, 6)}••••${p.apiKey.slice(-4)}` : "••••••••";
                return `
                  <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:10px;border-radius:12px;background:var(--surface);border:1px solid ${active ? "var(--sister-accent)" : "var(--outline)"};">
                    <div>
                      <div style="font-size:13.5px;font-weight:700;">${escapeHtml(p.label)} ${active ? `<span class="order-badge">Active</span>` : ""}</div>
                      <div style="font-size:12px;color:var(--on-surface-variant);">${escapeHtml(masked)}</div>
                    </div>
                    <div style="display:flex;gap:6px;">
                      ${!active ? `<button class="outline-pill-btn" style="padding:5px 11px;font-size:12px;" data-use-profile="${escapeHtml(p.id)}" type="button">Use</button>` : ""}
                      <button class="outline-pill-btn" style="padding:5px 11px;font-size:12px;" data-edit-profile="${escapeHtml(p.id)}" type="button">Edit</button>
                      <button class="mini-icon-btn" data-delete-profile="${escapeHtml(p.id)}" title="Delete profile" type="button">🗑</button>
                    </div>
                  </div>
                `;
              })
              .join("")
      }
      <form id="key-profile-form" style="display:flex;flex-direction:column;gap:10px;margin-top:6px;">
        <div style="font-size:13px;font-weight:700;">${editing ? "Edit Key Profile" : "Add Key Profile"}</div>
        <div class="field-group">
          <label for="profile-label-input">Profile Name</label>
          <input id="profile-label-input" class="text-input" placeholder="e.g. Main Account" value="${escapeHtml(editing?.label || "")}" required />
        </div>
        <div class="field-group">
          <label for="profile-key-input">Google AI Studio API Key (aistudio.google.com/apikey)</label>
          <input id="profile-key-input" type="password" class="text-input" placeholder="AIza..." value="${escapeHtml(editing?.apiKey || "")}" required />
        </div>
        <div style="display:flex;gap:8px;">
          <button class="primary-pill-btn" type="submit">${editing ? "Update Profile" : "Save Profile"}</button>
          ${editing ? `<button class="outline-pill-btn" id="cancel-edit-profile-btn" type="button">Cancel</button>` : ""}
        </div>
      </form>
    </div>

    <details class="panel-card">
      <summary style="cursor:pointer;font-size:13px;font-weight:700;">GitHub Pages Firebase Web Config (${escapeHtml(FIREBASE_PROJECT_ID)})</summary>
      <div style="font-size:12px;color:var(--on-surface-variant);line-height:1.5;margin-top:8px;">
        To use Google Sign-In on GitHub Pages, add <strong>${escapeHtml(window.location.hostname || "your-username.github.io")}</strong> under Firebase Console → Authentication → Settings → Authorized domains. If you created a Web App in Firebase, paste its Web App ID below.
      </div>
      <form id="firebase-config-form" style="display:flex;flex-direction:column;gap:8px;margin-top:8px;">
        <div class="field-group">
          <label for="fb-appid-input">Firebase Web App ID (optional override)</label>
          <input id="fb-appid-input" class="text-input" value="${escapeHtml(fbCfg.appId)}" />
        </div>
        <div style="display:flex;gap:8px;">
          <button class="outline-pill-btn" type="submit">Save &amp; Reload</button>
          <button class="outline-pill-btn" id="fb-reset-btn" type="button">Reset Default</button>
        </div>
      </form>
    </details>
  `;
}

function renderSeasonModal() {
  const pref = getSeasonPreference();
  const detected = resolveSeasonEdition("AUTO");
  dom.seasonModalBody.innerHTML = SEASON_PREFERENCES.map((item) => {
    const active = pref === item.id;
    const ed = item.id === "AUTO" ? detected : SEASON_EDITIONS[item.id];
    const desc =
      item.id === "AUTO" ? `Currently detected: ${detected.label}` : SEASON_EDITIONS[item.id].desc;
    return `
      <button class="history-chat-card ${active ? "current" : ""}" style="--card-accent:${ed.accent};--card-soft:color-mix(in srgb, ${ed.accent} 16%, var(--surface));align-items:center;" data-select-season-pref="${item.id}" type="button">
        <span style="font-size:22px;">${SEASON_ICONS[ed.id] || "🌸"}</span>
        <div style="flex:1;">
          <div style="font-weight:700;font-size:14px;">${escapeHtml(item.label)}</div>
          <div style="font-size:12px;color:var(--on-surface-variant);">${escapeHtml(desc)}</div>
        </div>
        ${active ? `<span class="order-badge">Active</span>` : ""}
      </button>
    `;
  }).join("");
}

function renderApkModal() {
  const repoSlug = detectGitHubRepoSlug();
  const rel = state.apkRelease;
  const apkAsset =
    rel?.assets?.find((a) => a.name === "nakano-chat-android.apk") ||
    rel?.assets?.find((a) => a.name.endsWith(".apk"));
  const releaseApkAsset = rel?.assets?.find((a) => a.name === "nakano-chat-android-release.apk");

  dom.apkModalBody.innerHTML = `
    <div class="panel-card">
      ${
        state.apkLoading
          ? `<div style="font-size:13px;color:var(--on-surface-variant);">Checking latest GitHub Release APK…</div>`
          : apkAsset
            ? `
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div>
              <div style="font-size:11px;font-weight:700;color:#1CA35A;">LATEST ANDROID RELEASE</div>
              <div style="font-size:17px;font-weight:700;">${escapeHtml(rel.name || rel.tag_name)}</div>
              <div style="font-size:12px;color:var(--on-surface-variant);">Universal APK (Android 13–16) • ${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB</div>
            </div>
          </div>
          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:6px;">
            <a class="primary-pill-btn" style="text-decoration:none;background:#1CA35A;" href="${escapeHtml(apkAsset.browser_download_url)}">⬇ Download Universal APK</a>
            ${
              releaseApkAsset
                ? `<a class="outline-pill-btn" style="text-decoration:none;" href="${escapeHtml(releaseApkAsset.browser_download_url)}">Signed Release APK</a>`
                : ""
            }
            <a class="outline-pill-btn" style="text-decoration:none;" href="${escapeHtml(rel.html_url)}" target="_blank" rel="noopener">View Release Notes ↗</a>
          </div>`
            : `
          <div style="font-size:13px;color:var(--on-surface-variant);line-height:1.5;">
            ${escapeHtml(state.apkError || "Enter your GitHub repository (owner/repo) to fetch the latest APK release from GitHub Actions.")}
          </div>
          ${
            repoSlug
              ? `<a class="outline-pill-btn" style="text-decoration:none;width:fit-content;" href="https://github.com/${escapeHtml(repoSlug)}/releases" target="_blank" rel="noopener">Open GitHub Releases ↗</a>`
              : ""
          }`
      }
    </div>

    <form id="repo-slug-form" class="panel-card">
      <div class="field-group">
        <label for="repo-slug-input">GitHub Repository (owner/repo)</label>
        <input id="repo-slug-input" class="text-input" placeholder="e.g. yourname/nakano-chat" value="${escapeHtml(repoSlug)}" />
      </div>
      <button class="outline-pill-btn" style="width:fit-content;" type="submit">Check Releases</button>
    </form>
  `;
}

function renderAll() {
  applyThemeTokens();
  renderRail();
  renderHeader();
  renderSpotlightAndScenes();
  renderWelcome();
  renderMessages();
  renderComposer();
  renderInspector();
  if (!dom.accountModal.classList.contains("hidden")) renderAccountModal();
  if (!dom.seasonModal.classList.contains("hidden")) renderSeasonModal();
  if (!dom.apkModal.classList.contains("hidden")) renderApkModal();
}

function showLorePillForSister(sister) {
  const facts = sister.microLoreFacts || [];
  if (facts.length === 0) return;
  const idx = state.loreIndexMap[sister.id] || 0;
  const fact = facts[idx % facts.length];
  state.loreIndexMap[sister.id] = idx + 1;

  dom.lorePillAvatar.src = sister.avatar;
  dom.lorePillHeader.textContent = `${sister.orderNumber} • ${sister.firstName.toUpperCase()} LORE`;
  dom.lorePillText.textContent = fact;
  dom.lorePill.classList.remove("hidden");

  clearTimeout(state.loreTimer);
  state.loreTimer = setTimeout(() => {
    dom.lorePill.classList.add("hidden");
  }, 4800);
}

async function loadOrGenerateWelcome(forceRefresh = false) {
  const sister = findSisterById(state.selectedSisterId);
  const activeKey = getActiveProfile();
  if (!activeKey?.apiKey) {
    state.welcomeStatus = "needs_key";
    state.welcomeText = "";
    renderWelcome();
    return;
  }

  const sisterState = getActiveSisterState(sister.id);
  const season = getResolvedSeason();
  const modelId = getSelectedModelId();
  const cacheKey = `${sister.id}|${sisterState.selectedScene}|${sisterState.arcStage}|${season.id}|${modelId}`;

  if (!forceRefresh && state.welcomeCache[cacheKey]) {
    state.welcomeStatus = "ready";
    state.welcomeText = state.welcomeCache[cacheKey];
    renderWelcome();
    return;
  }

  state.welcomeAbort?.abort();
  state.welcomeAbort = new AbortController();
  state.welcomeStatus = "loading";
  state.welcomeText = "";
  state.welcomeError = "";
  renderWelcome();

  const scene = CANON_SCENES.find((s) => s.id === sisterState.selectedScene) || CANON_SCENES[0];
  const arcStage = CANON_ARC_STAGES.find((a) => a.id === sisterState.arcStage) || CANON_ARC_STAGES[0];

  try {
    const final = await streamWelcomeGreeting({
      apiKey: activeKey.apiKey,
      modelId,
      sister,
      scene,
      arcStage,
      affinityScore: sisterState.affinityScore ?? 35,
      season,
      signal: state.welcomeAbort.signal,
      onChunk: (partial) => {
        state.welcomeStatus = "streaming";
        state.welcomeText = partial;
        renderWelcome();
      },
    });
    if (final) {
      state.welcomeCache[cacheKey] = final;
      state.welcomeStatus = "ready";
      state.welcomeText = final;
    } else {
      state.welcomeStatus = "error";
      state.welcomeError = `${sister.firstName} didn't say hello yet.`;
    }
    renderWelcome();
  } catch (err) {
    if (err?.name === "AbortError") return;
    state.welcomeStatus = "error";
    state.welcomeError = err?.message || "Couldn't generate welcome greeting.";
    renderWelcome();
  }
}

function selectSister(sisterId) {
  if (state.selectedSisterId === sisterId) return;
  state.replyAbort?.abort();
  state.replyStatus = "idle";
  state.pendingPrompt = "";
  state.streamingReply = "";
  state.selectedSisterId = sisterId;
  closeMobileOverlays();
  renderAll();
  showLorePillForSister(findSisterById(sisterId));
  loadOrGenerateWelcome(false);
}

function cycleSister(delta) {
  const idx = NAKANO_SISTERS.findIndex((s) => s.id === state.selectedSisterId);
  const nextIdx = (idx + delta + NAKANO_SISTERS.length) % NAKANO_SISTERS.length;
  selectSister(NAKANO_SISTERS[nextIdx].id);
}

async function sendPrompt(overrideText = null) {
  const raw = overrideText ?? dom.chatInput.value;
  const prompt = raw.trim();
  if (!prompt) return;
  if (state.replyStatus === "waiting" || state.replyStatus === "streaming") return;

  const activeKey = getActiveProfile();
  if (!activeKey?.apiKey) {
    openModal("account-modal");
    showToast("Add a Google AI Studio API key first.");
    return;
  }

  if (overrideText === null) {
    dom.chatInput.value = "";
    dom.chatInput.style.height = "auto";
  }

  const sister = findSisterById(state.selectedSisterId);
  const sisterState = getActiveSisterState(sister.id);
  const scene = CANON_SCENES.find((s) => s.id === sisterState.selectedScene) || CANON_SCENES[0];
  const arcStage = CANON_ARC_STAGES.find((a) => a.id === sisterState.arcStage) || CANON_ARC_STAGES[0];
  const season = getResolvedSeason();
  const modelId = getSelectedModelId();
  const priorMessages = [...getSelectedHistory()];

  if (isSignedIn()) {
    await saveCloudMessage(state.user.uid, { sisterId: sister.id, isFromUser: true, text: prompt });
  } else {
    if (!Array.isArray(state.localData.allHistories[sister.id])) {
      state.localData.allHistories[sister.id] = [];
    }
    state.localData.allHistories[sister.id].push({
      id: crypto.randomUUID(),
      sisterId: sister.id,
      senderRole: "user",
      isFromUser: true,
      text: prompt,
      createdAt: Date.now(),
    });
    saveLocalStore(state.localData);
  }

  state.replyAbort?.abort();
  state.replyAbort = new AbortController();
  state.replyStatus = "waiting";
  state.pendingPrompt = prompt;
  state.streamingReply = "";
  state.replyError = "";
  renderMessages();
  renderComposer();
  dom.stageStream.scrollTop = dom.stageStream.scrollHeight;

  try {
    const finalReply = await streamSisterReply({
      apiKey: activeKey.apiKey,
      modelId,
      sister,
      scene,
      arcStage,
      affinityScore: sisterState.affinityScore ?? 35,
      season,
      priorMessages,
      userPrompt: prompt,
      signal: state.replyAbort.signal,
      onChunk: (partial) => {
        state.replyStatus = "streaming";
        state.streamingReply = partial;
        renderMessages();
        dom.stageStream.scrollTop = dom.stageStream.scrollHeight;
      },
    });

    if (!finalReply) {
      throw new Error(`${sister.firstName} didn't respond. Try again.`);
    }

    const nextAffinity = Math.min(100, (sisterState.affinityScore ?? 35) + 3);
    if (isSignedIn()) {
      await saveCloudMessage(state.user.uid, { sisterId: sister.id, isFromUser: false, text: finalReply });
      await saveCloudSisterState(state.user.uid, {
        sisterId: sister.id,
        affinityScore: nextAffinity,
        arcStage: sisterState.arcStage,
        selectedScene: sisterState.selectedScene,
      });
    } else {
      state.localData.allHistories[sister.id].push({
        id: crypto.randomUUID(),
        sisterId: sister.id,
        senderRole: "model",
        isFromUser: false,
        text: finalReply,
        createdAt: Date.now(),
      });
      state.localData.sisterStates[sister.id] = { ...sisterState, affinityScore: nextAffinity };
      saveLocalStore(state.localData);
    }

    state.replyStatus = "idle";
    state.pendingPrompt = "";
    state.streamingReply = "";
    renderAll();
    dom.stageStream.scrollTop = dom.stageStream.scrollHeight;
  } catch (err) {
    if (err?.name === "AbortError") return;
    state.replyStatus = "error";
    state.replyError = err?.message || `Could not reach ${sister.firstName}.`;
    renderMessages();
    renderComposer();
  }
}

async function fetchLatestApkRelease(repoSlug = detectGitHubRepoSlug()) {
  if (!repoSlug || !repoSlug.includes("/")) {
    state.apkError = "Set your GitHub repo slug (owner/repo) below to fetch the latest APK release.";
    return;
  }
  state.apkLoading = true;
  state.apkError = "";
  renderAll();
  try {
    const res = await fetch(`https://api.github.com/repos/${repoSlug}/releases/latest`);
    if (!res.ok) throw new Error(`No published release found yet for ${repoSlug} (HTTP ${res.status}).`);
    state.apkRelease = await res.json();
  } catch (err) {
    state.apkRelease = null;
    state.apkError = err?.message || "Could not load GitHub Releases.";
  } finally {
    state.apkLoading = false;
    renderAll();
  }
}

function openModal(id) {
  document.getElementById(id).classList.remove("hidden");
  renderAll();
}

function closeModal(id) {
  document.getElementById(id).classList.add("hidden");
}

function closeMobileOverlays() {
  dom.rail.classList.remove("open");
  dom.inspectorPanel.classList.remove("open");
  dom.backdrop.classList.add("hidden");
}

// Event Wiring
dom.mobileDrawerBtn.addEventListener("click", () => {
  dom.rail.classList.add("open");
  dom.backdrop.classList.remove("hidden");
});

dom.mobileInspectorBtn.addEventListener("click", () => {
  dom.inspectorPanel.classList.add("open");
  dom.backdrop.classList.remove("hidden");
});

dom.closeInspectorBtn.addEventListener("click", closeMobileOverlays);
dom.backdrop.addEventListener("click", closeMobileOverlays);

dom.themeToggleBtn.addEventListener("click", () => {
  state.isDark = !state.isDark;
  localStorage.setItem(THEME_STORAGE_KEY, state.isDark ? "dark" : "light");
  renderAll();
});

dom.prevSisterBtn.addEventListener("click", () => cycleSister(-1));
dom.nextSisterBtn.addEventListener("click", () => cycleSister(1));
dom.welcomeRefreshBtn.addEventListener("click", () => loadOrGenerateWelcome(true));
dom.welcomeBookmarkBtn.addEventListener("click", () => toggleBookmark(state.welcomeText));

dom.lorePillDossierBtn.addEventListener("click", () => {
  dom.lorePill.classList.add("hidden");
  state.inspectorTab = "dossier";
  if (window.innerWidth <= 1220) {
    dom.inspectorPanel.classList.add("open");
    dom.backdrop.classList.remove("hidden");
  }
  renderInspector();
});
dom.lorePillCloseBtn.addEventListener("click", () => dom.lorePill.classList.add("hidden"));

document.getElementById("rail-history-btn").addEventListener("click", () => {
  state.inspectorTab = "history";
  state.inspectedHistorySisterId = null;
  closeMobileOverlays();
  if (window.innerWidth <= 1220) {
    dom.inspectorPanel.classList.add("open");
    dom.backdrop.classList.remove("hidden");
  }
  renderInspector();
});

document.getElementById("rail-season-btn").addEventListener("click", () => {
  closeMobileOverlays();
  openModal("season-modal");
});
dom.headerSeasonBtn.addEventListener("click", () => openModal("season-modal"));

document.getElementById("rail-account-btn").addEventListener("click", () => {
  closeMobileOverlays();
  openModal("account-modal");
});
dom.headerAccountBtn.addEventListener("click", () => openModal("account-modal"));

document.getElementById("rail-apk-btn").addEventListener("click", () => {
  closeMobileOverlays();
  openModal("apk-modal");
  fetchLatestApkRelease();
});
dom.headerApkBtn.addEventListener("click", () => {
  openModal("apk-modal");
  fetchLatestApkRelease();
});

document.querySelectorAll("[data-close-modal]").forEach((btn) => {
  btn.addEventListener("click", () => closeModal(btn.dataset.closeModal));
});
document.querySelectorAll(".modal-overlay").forEach((overlay) => {
  overlay.addEventListener("click", (e) => {
    if (e.target === overlay) overlay.classList.add("hidden");
  });
});

document.querySelectorAll(".inspector-tab").forEach((tabBtn) => {
  tabBtn.addEventListener("click", () => {
    state.inspectorTab = tabBtn.dataset.tab;
    renderInspector();
  });
});

dom.sendBtn.addEventListener("click", () => sendPrompt(null));
dom.chatInput.addEventListener("focus", () => dom.lorePill.classList.add("hidden"));
dom.chatInput.addEventListener("input", () => {
  dom.chatInput.style.height = "auto";
  dom.chatInput.style.height = `${Math.min(120, dom.chatInput.scrollHeight)}px`;
});
dom.chatInput.addEventListener("keydown", (e) => {
  if (e.key === "Enter" && !e.shiftKey) {
    e.preventDefault();
    sendPrompt(null);
  }
});

// Keyboard shortcuts Alt+1..5 and Alt+ArrowLeft/Right
window.addEventListener("keydown", (e) => {
  if (!e.altKey) return;
  if (e.key >= "1" && e.key <= "5") {
    e.preventDefault();
    selectSister(NAKANO_SISTERS[Number(e.key) - 1].id);
  } else if (e.key === "ArrowLeft") {
    e.preventDefault();
    cycleSister(-1);
  } else if (e.key === "ArrowRight") {
    e.preventDefault();
    cycleSister(1);
  }
});

// Touch swipe switching on stage viewport
let touchStartX = null;
dom.stageViewport.addEventListener("touchstart", (e) => {
  touchStartX = e.touches?.[0]?.clientX ?? null;
});
dom.stageViewport.addEventListener("touchend", (e) => {
  if (touchStartX === null) return;
  const endX = e.changedTouches?.[0]?.clientX ?? touchStartX;
  const dx = endX - touchStartX;
  touchStartX = null;
  if (Math.abs(dx) >= 68) {
    cycleSister(dx < 0 ? 1 : -1);
  }
});

async function toggleBookmark(quoteText) {
  const clean = (quoteText || "").trim();
  if (!clean) return;
  const sister = findSisterById(state.selectedSisterId);
  const sisterState = getActiveSisterState(sister.id);
  const existing = getBookmarks().find(
    (b) => b.sisterId === sister.id && (b.quoteText || "").trim() === clean
  );

  if (isSignedIn()) {
    if (existing) {
      await deleteCloudBookmark(state.user.uid, existing.id);
      showToast("Bookmark removed.");
    } else {
      await saveCloudBookmark(state.user.uid, {
        sisterId: sister.id,
        sceneId: sisterState.selectedScene,
        arcStage: sisterState.arcStage,
        quoteText: clean,
      });
      showToast("Quote bookmarked to cloud.");
    }
  } else {
    if (existing) {
      state.localData.bookmarks = state.localData.bookmarks.filter((b) => b.id !== existing.id);
      showToast("Bookmark removed.");
    } else {
      state.localData.bookmarks.unshift({
        id: crypto.randomUUID(),
        sisterId: sister.id,
        sceneId: sisterState.selectedScene,
        arcStage: sisterState.arcStage,
        quoteText: clean,
        createdAt: Date.now(),
      });
      showToast("Quote bookmarked locally.");
    }
    saveLocalStore(state.localData);
    renderAll();
  }
}

async function updateSisterProgress(sisterId, updates) {
  const current = getActiveSisterState(sisterId);
  const next = { ...current, ...updates };
  if (isSignedIn()) {
    await saveCloudSisterState(state.user.uid, next);
  } else {
    state.localData.sisterStates[sisterId] = next;
    saveLocalStore(state.localData);
    renderAll();
  }
  loadOrGenerateWelcome(true);
}

// Delegated Click Handling
document.addEventListener("click", async (e) => {
  const el = e.target.closest("[data-select-sister], [data-select-scene], [data-topic], [data-toggle-bookmark], [data-open-account], [data-google-signin], [data-google-signout], [data-retry-welcome], [data-retry-reply], [data-dismiss-reply-error], [data-select-arc], [data-reset-arc], [data-inspect-chat], [data-jump-chat], [data-back-history], [data-clear-chat], [data-delete-bookmark], [data-select-season-pref], [data-upgrade-model], [data-select-model], [data-use-profile], [data-edit-profile], [data-delete-profile]");
  if (!el) return;

  if (el.dataset.selectSister) {
    selectSister(el.dataset.selectSister);
  } else if (el.dataset.selectScene) {
    await updateSisterProgress(state.selectedSisterId, { selectedScene: el.dataset.selectScene });
  } else if (el.dataset.topic) {
    await sendPrompt(el.dataset.topic);
  } else if (el.dataset.toggleBookmark) {
    await toggleBookmark(decodeURIComponent(el.dataset.toggleBookmark));
  } else if (el.dataset.openAccount) {
    openModal("account-modal");
  } else if (el.dataset.googleSignin) {
    state.authError = null;
    try {
      await signInWithGoogleBrowser();
    } catch (err) {
      state.authError = err?.message || "Google Sign-In failed.";
      openModal("account-modal");
    }
  } else if (el.dataset.googleSignout) {
    await signOutBrowser();
    showToast("Signed out.");
  } else if (el.dataset.retryWelcome) {
    loadOrGenerateWelcome(true);
  } else if (el.dataset.retryReply) {
    const prompt = state.pendingPrompt;
    state.replyStatus = "idle";
    await sendPrompt(prompt);
  } else if (el.dataset.dismissReplyError) {
    state.replyStatus = "idle";
    state.pendingPrompt = "";
    renderMessages();
    renderComposer();
  } else if (el.dataset.selectArc) {
    const score = baselineScoreFor(state.selectedSisterId, el.dataset.selectArc);
    await updateSisterProgress(state.selectedSisterId, {
      arcStage: el.dataset.selectArc,
      affinityScore: score,
    });
  } else if (el.dataset.resetArc) {
    const base = defaultProgressFor(state.selectedSisterId);
    await updateSisterProgress(state.selectedSisterId, base);
    showToast("Reset to canon start.");
  } else if (el.dataset.jumpChat) {
    e.stopPropagation();
    state.inspectedHistorySisterId = null;
    selectSister(el.dataset.jumpChat);
  } else if (el.dataset.inspectChat) {
    state.inspectedHistorySisterId = el.dataset.inspectChat;
    renderInspector();
  } else if (el.dataset.backHistory) {
    state.inspectedHistorySisterId = null;
    renderInspector();
  } else if (el.dataset.clearChat) {
    const targetId = el.dataset.clearChat;
    const s = findSisterById(targetId);
    if (!window.confirm(`Clear conversation history with ${s.firstName}? Bookmarks stay saved.`)) return;
    if (isSignedIn()) {
      await clearCloudConversation(state.user.uid, targetId);
    } else {
      state.localData.allHistories[targetId] = [];
      saveLocalStore(state.localData);
      renderAll();
    }
    showToast(`Cleared chat with ${s.firstName}.`);
  } else if (el.dataset.deleteBookmark) {
    if (isSignedIn()) {
      await deleteCloudBookmark(state.user.uid, el.dataset.deleteBookmark);
    } else {
      state.localData.bookmarks = state.localData.bookmarks.filter((b) => b.id !== el.dataset.deleteBookmark);
      saveLocalStore(state.localData);
      renderAll();
    }
  } else if (el.dataset.selectSeasonPref) {
    const pref = el.dataset.selectSeasonPref;
    if (isSignedIn()) {
      await selectCloudSeason(state.user.uid, pref, getSelectedModelId());
    } else {
      state.localData.seasonPreference = pref;
      saveLocalStore(state.localData);
    }
    closeModal("season-modal");
    renderAll();
    loadOrGenerateWelcome(true);
  } else if (el.dataset.upgradeModel || el.dataset.selectModel) {
    const modelId = el.dataset.upgradeModel || el.dataset.selectModel;
    state.localData.selectedModelId = modelId;
    saveLocalStore(state.localData);
    if (isSignedIn()) {
      await selectCloudModel(state.user.uid, getActiveProfile()?.id, modelId);
    }
    renderAll();
    loadOrGenerateWelcome(true);
    showToast(`Switched model to ${modelId}.`);
  } else if (el.dataset.useProfile) {
    const pid = el.dataset.useProfile;
    if (isSignedIn()) {
      await switchCloudKeyProfile(state.user.uid, pid, getSelectedModelId());
    } else {
      state.localData.activeProfileId = pid;
      saveLocalStore(state.localData);
      renderAll();
    }
    loadOrGenerateWelcome(true);
  } else if (el.dataset.editProfile) {
    state.editingProfileId = el.dataset.editProfile;
    renderAccountModal();
  } else if (el.dataset.deleteProfile) {
    const pid = el.dataset.deleteProfile;
    const profiles = getProfiles();
    const wasActive = getActiveProfile()?.id === pid;
    const fallback = profiles.find((p) => p.id !== pid)?.id || null;
    if (isSignedIn()) {
      await deleteCloudKeyProfile(state.user.uid, {
        profileId: pid,
        wasActive,
        fallbackProfileId: fallback,
        currentModelId: getSelectedModelId(),
      });
    } else {
      state.localData.profiles = profiles.filter((p) => p.id !== pid);
      if (wasActive) state.localData.activeProfileId = fallback;
      saveLocalStore(state.localData);
      renderAll();
    }
  }
});

document.addEventListener("submit", async (e) => {
  if (e.target.id === "key-profile-form") {
    e.preventDefault();
    const label = document.getElementById("profile-label-input").value.trim();
    const apiKey = document.getElementById("profile-key-input").value.trim();
    try {
      if (isSignedIn()) {
        await saveCloudKeyProfile(state.user.uid, {
          existingProfileId: state.editingProfileId,
          label,
          apiKey,
          modelId: getSelectedModelId(),
          makeActive: true,
        });
      } else {
        if (label.length < 1 || apiKey.length < 10) {
          throw new Error("Enter a valid profile name and Gemini API key.");
        }
        if (state.editingProfileId) {
          state.localData.profiles = state.localData.profiles.map((p) =>
            p.id === state.editingProfileId ? { ...p, label, apiKey } : p
          );
        } else {
          const id = crypto.randomUUID();
          state.localData.profiles.push({ id, label, apiKey });
          state.localData.activeProfileId = id;
        }
        saveLocalStore(state.localData);
      }
      state.editingProfileId = null;
      renderAll();
      loadOrGenerateWelcome(true);
      showToast("API key profile saved.");
    } catch (err) {
      showToast(err?.message || "Failed to save key profile.");
    }
  } else if (e.target.id === "firebase-config-form") {
    e.preventDefault();
    const appId = document.getElementById("fb-appid-input").value.trim();
    if (appId) {
      saveFirebaseWebConfigOverride({ appId });
      window.location.reload();
    }
  } else if (e.target.id === "repo-slug-form") {
    e.preventDefault();
    const slug = document.getElementById("repo-slug-input").value.trim();
    localStorage.setItem(REPO_OVERRIDE_KEY, slug);
    fetchLatestApkRelease(slug);
  }
});

document.addEventListener("click", (e) => {
  if (e.target.id === "cancel-edit-profile-btn") {
    state.editingProfileId = null;
    renderAccountModal();
  } else if (e.target.id === "fb-reset-btn") {
    clearFirebaseWebConfigOverride();
    window.location.reload();
  }
});

// Bootstrap Theme, Auth Observer & Latest APK Check
const savedTheme = localStorage.getItem(THEME_STORAGE_KEY);
state.isDark = savedTheme
  ? savedTheme === "dark"
  : window.matchMedia?.("(prefers-color-scheme: dark)")?.matches || false;

try {
  initFirebaseAuthObserver((user) => {
    state.cloudUnsub?.();
    state.cloudUnsub = null;
    state.user = user;
    if (user?.uid) {
      state.cloudUnsub = subscribeUserCloudData(user.uid, {
        onSettings: (settings) => {
          state.cloudSettings = settings;
          renderAll();
          loadOrGenerateWelcome(false);
        },
        onProfiles: (profiles) => {
          state.cloudProfiles = profiles;
          renderAll();
          loadOrGenerateWelcome(false);
        },
        onSisterStates: (states) => {
          state.cloudSisterStates = states;
          renderAll();
        },
        onBookmarks: (bookmarks) => {
          state.cloudBookmarks = bookmarks;
          renderAll();
        },
        onAllHistories: (histories) => {
          state.cloudHistories = histories;
          renderAll();
        },
        onError: (err) => {
          state.syncError = err?.message || "Firestore sync error.";
        },
      });
    }
    renderAll();
    loadOrGenerateWelcome(false);
  });
} catch (err) {
  state.authError = err?.message || "Firebase initialization error.";
}

renderAll();
loadOrGenerateWelcome(false);
if (detectGitHubRepoSlug()) {
  fetchLatestApkRelease();
}

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { APP_CONFIG, createEl, getGoogleMapsBrowserKey, setGoogleMapsBrowserKey } from "./config.js";
import { initNavigation } from "./navigation.js";

async function init() {
    const user = await requireAuth(["ADMIN"]);
    if (!user) return;
    initNavigation(user, "System Settings");

    renderConfig();
    bindGoogleMapsKeyControls();
    document.getElementById("refreshSettingsBtn")?.addEventListener("click", checkHealth);
    await checkHealth();
}

function bindGoogleMapsKeyControls() {
    const input = document.getElementById("gmapsKeyInput");
    const status = document.getElementById("gmapsKeyStatus");
    const existing = getGoogleMapsBrowserKey();
    if (status) {
        status.textContent = existing ? "Google Maps Browser API Key is active for this session." : "No key configured (Emergency Map uses OpenStreetMap fallback).";
    }
    document.getElementById("saveGmapsKeyBtn")?.addEventListener("click", () => {
        setGoogleMapsBrowserKey(input?.value || "");
        if (input) input.value = "";
        const nowSet = Boolean(getGoogleMapsBrowserKey());
        if (status) status.textContent = nowSet ? "Google Maps Browser API Key saved for this session." : "Key cleared.";
    });
    document.getElementById("clearGmapsKeyBtn")?.addEventListener("click", () => {
        setGoogleMapsBrowserKey("");
        if (input) input.value = "";
        if (status) status.textContent = "Google Maps Browser API Key cleared (using OpenStreetMap fallback).";
    });
}

function renderConfig() {
    const box = document.getElementById("settingsConfigBox");
    if (!box) return;
    box.textContent = "";
    box.appendChild(createEl("div", "mb-1", `Backend REST API: ${APP_CONFIG.API_BASE_URL}`));
    box.appendChild(createEl("div", "mb-1", `WebSocket Endpoint: ${APP_CONFIG.WS_URL}`));
    box.appendChild(createEl("div", "", `AI Stream Base: ${window.__DRISHTI_AI_URL__ || "http://127.0.0.1:8000"}`));
}

async function checkHealth() {
    const box = document.getElementById("settingsHealthBox");
    if (!box) return;
    box.textContent = "Checking backend and AI service health...";
    const [sysRes, aiRes] = await Promise.all([
        api.get("/system/health").catch(err => ({ error: err.message })),
        api.get("/ai/health").catch(err => ({ error: err.message }))
    ]);
    box.textContent = "";
    const sysStatus = sysRes.error ? `Error: ${sysRes.error}` : `Java Backend: ${(sysRes.data && sysRes.data.status) || "UP"}`;
    const aiStatus = aiRes.error ? `Error: ${aiRes.error}` : `Python AI Service: ${(aiRes.data && aiRes.data.aiServiceStatus) || "AVAILABLE"}`;
    box.appendChild(createEl("div", "mb-1 fw-semibold", sysStatus));
    box.appendChild(createEl("div", "fw-semibold", aiStatus));
}

init();

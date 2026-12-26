/* ============================================================================
   DRISHTI SURAKSHA — Frontend Configuration & Safe DOM Helpers
   ============================================================================ */

const DEFAULT_API_BASE = (window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1" || window.location.protocol === "file:")
    ? "http://localhost:8080/api/v1"
    : `${window.location.origin}/api/v1`;

export const APP_CONFIG = {
    API_BASE_URL: window.__DRISHTI_API_URL__ || DEFAULT_API_BASE,
    WS_URL: (window.__DRISHTI_API_URL__ || DEFAULT_API_BASE).replace(/^http/, "ws").replace(/\/api\/v1$/, "/ws"),
    APP_NAME: "DRISHTI SURAKSHA",
    TAGLINE: "Detect • Alert • Respond • Save Lives."
};

/**
 * Safely creates a DOM element with textContent (prevents XSS from API strings).
 */
export function createEl(tag, className = "", text = null) {
    const el = document.createElement(tag);
    if (className) el.className = className;
    if (text !== null && text !== undefined) el.textContent = String(text);
    return el;
}

export function formatUtcDate(isoString) {
    if (!isoString) return "—";
    const d = new Date(isoString);
    if (Number.isNaN(d.getTime())) return String(isoString);
    return d.toLocaleString();
}

export function statusBadgeClass(status) {
    switch (status) {
        case "ONLINE":
        case "ACTIVE":
        case "AVAILABLE":
        case "VERIFIED":
        case "RESOLVED":
        case "COMPLETED":
        case "ACKNOWLEDGED":
            return "ds-badge ds-badge-emerald";
        case "PENDING_VERIFICATION":
        case "DETECTED":
        case "DISPATCH_REQUESTED":
        case "REQUESTED":
        case "APPROVED":
        case "TEAM_ASSIGNED":
        case "EN_ROUTE":
        case "ARRIVED":
        case "RESPONSE_IN_PROGRESS":
        case "MAINTENANCE":
        case "BUSY":
        case "HIGH":
        case "MEDIUM":
            return "ds-badge ds-badge-amber";
        case "CRITICAL":
        case "OFFLINE":
        case "BLOCKED":
        case "CANCELLED":
        case "FAILED":
            return "ds-badge ds-badge-critical";
        default:
            return "ds-badge ds-badge-neutral";
    }
}

export function getRootPrefix() {
    return window.location.pathname.includes("/pages/") ? "../" : "./";
}

export function getGoogleMapsBrowserKey() {
    return (window.__DRISHTI_GOOGLE_MAPS_KEY__ || sessionStorage.getItem("ds_gmaps_browser_key") || "").trim();
}

export function setGoogleMapsBrowserKey(key) {
    const cleaned = (key || "").trim();
    if (cleaned) {
        sessionStorage.setItem("ds_gmaps_browser_key", cleaned);
    } else {
        sessionStorage.removeItem("ds_gmaps_browser_key");
    }
}

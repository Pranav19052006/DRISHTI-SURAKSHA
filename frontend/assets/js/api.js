/* ============================================================================
   DRISHTI SURAKSHA — Centralized REST API Client
   ============================================================================ */

import { APP_CONFIG, getRootPrefix } from "./config.js";

const TOKEN_KEY = "ds_access_token";
const USER_KEY = "ds_user";

export class ApiError extends Error {
    constructor(status, message) {
        super(message);
        this.status = status;
    }
}

export function getStoredToken() {
    return sessionStorage.getItem(TOKEN_KEY);
}

export function setAuthSession(accessToken, user) {
    sessionStorage.setItem(TOKEN_KEY, accessToken);
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearAuthSession() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
}

export function getStoredUser() {
    const raw = sessionStorage.getItem(USER_KEY);
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch {
        return null;
    }
}

async function request(method, path, body = null, options = {}) {
    const headers = { "Accept": "application/json" };
    if (body !== null) {
        headers["Content-Type"] = "application/json";
    }

    const token = getStoredToken();
    if (token && !options.skipAuth) {
        headers["Authorization"] = `Bearer ${token}`;
    }

    let response;
    try {
        response = await fetch(`${APP_CONFIG.API_BASE_URL}${path}`, {
            method,
            headers,
            body: body !== null ? JSON.stringify(body) : null
        });
    } catch {
        throw new ApiError(0, "Unable to reach the Java backend server. Ensure it is running on port 8080.");
    }

    let payload = null;
    const contentType = response.headers.get("content-type") || "";
    if (contentType.includes("application/json")) {
        payload = await response.json().catch(() => null);
    }

    if (!response.ok) {
        if (response.status === 401 && !options.skipAuthRedirect) {
            clearAuthSession();
            if (!window.location.pathname.endsWith("login.html")) {
                window.location.href = `${getRootPrefix()}login.html`;
            }
        }
        const message = (payload && payload.message) ? payload.message : `Request failed (HTTP ${response.status})`;
        throw new ApiError(response.status, message);
    }

    return payload;
}

export const api = {
    get: (path, options) => request("GET", path, null, options),
    post: (path, body, options) => request("POST", path, body, options),
    put: (path, body, options) => request("PUT", path, body, options),
    patch: (path, body, options) => request("PATCH", path, body, options),
    delete: (path, options) => request("DELETE", path, null, options),
    upload: async (path, formData) => {
        const headers = { "Accept": "application/json" };
        const token = getStoredToken();
        if (token) headers["Authorization"] = `Bearer ${token}`;
        let response;
        try {
            response = await fetch(`${APP_CONFIG.API_BASE_URL}${path}`, {
                method: "POST",
                headers,
                body: formData
            });
        } catch {
            throw new ApiError(0, "Unable to reach the Java backend server.");
        }
        const payload = await response.json().catch(() => null);
        if (!response.ok) {
            if (response.status === 401) {
                clearAuthSession();
                window.location.href = `${getRootPrefix()}login.html`;
            }
            throw new ApiError(response.status, (payload && payload.message) ? payload.message : `Upload failed (HTTP ${response.status})`);
        }
        return payload;
    }
};

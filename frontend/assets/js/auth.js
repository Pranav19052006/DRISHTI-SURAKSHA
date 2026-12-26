/* ============================================================================
   DRISHTI SURAKSHA — Authentication & Role Session Guards
   ============================================================================ */

import { api, clearAuthSession, getStoredToken, getStoredUser, setAuthSession } from "./api.js";
import { getRootPrefix } from "./config.js";

export async function login(email, password) {
    const res = await api.post("/auth/login", { email, password }, { skipAuth: true, skipAuthRedirect: true });
    if (res && res.success && res.data && res.data.accessToken) {
        setAuthSession(res.data.accessToken, res.data.user);
        return res.data.user;
    }
    throw new Error("Invalid login response from server.");
}

export async function logout() {
    try {
        if (getStoredToken()) {
            await api.post("/auth/logout", {}, { skipAuthRedirect: true });
        }
    } catch {
        // Proceed with local cleanup even if token was already expired.
    } finally {
        clearAuthSession();
        window.location.href = `${getRootPrefix()}login.html`;
    }
}

export function redirectByRole(role) {
    const prefix = getRootPrefix();
    if (role === "RESPONDER") {
        window.location.href = `${prefix}pages/responder-dashboard.html`;
    } else {
        window.location.href = `${prefix}dashboard.html`;
    }
}

export async function requireAuth(allowedRoles = null) {
    const token = getStoredToken();
    if (!token) {
        window.location.href = `${getRootPrefix()}login.html`;
        return null;
    }

    let user = getStoredUser();
    try {
        const me = await api.get("/auth/me");
        if (me && me.data) {
            user = me.data;
            sessionStorage.setItem("ds_user", JSON.stringify(user));
        }
    } catch {
        clearAuthSession();
        window.location.href = `${getRootPrefix()}login.html`;
        return null;
    }

    if (allowedRoles && !allowedRoles.includes(user.role)) {
        redirectByRole(user.role);
        return null;
    }

    return user;
}

/* ============================================================================
   DRISHTI SURAKSHA — Reusable Sidebar & Topbar Navigation
   ============================================================================ */

import { logout } from "./auth.js";
import { APP_CONFIG, createEl, getRootPrefix } from "./config.js";

const NAV_ITEMS = [
    { label: "Overview", icon: "bi-grid-1x2", href: "dashboard.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Live Monitoring", icon: "bi-camera-video", href: "pages/live-monitoring.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Incident Management", icon: "bi-exclamation-triangle", href: "pages/incidents.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Emergency Map", icon: "bi-geo-alt", href: "pages/emergency-map.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Dispatch Management", icon: "bi-send", href: "pages/dispatch.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Response Teams", icon: "bi-people", href: "pages/response-teams.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "AI Detection Logs", icon: "bi-cpu", href: "pages/ai-detections.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Evidence Vault", icon: "bi-folder2-open", href: "pages/evidence.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Analytics & Reports", icon: "bi-bar-chart-line", href: "pages/analytics.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Export Reports", icon: "bi-file-earmark-arrow-down", href: "pages/reports.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Camera Management", icon: "bi-webcam", href: "pages/cameras.html", roles: ["ADMIN", "OPERATOR"] },
    { label: "Emergency Contacts", icon: "bi-telephone-outbound", href: "pages/emergency-contacts.html", roles: ["ADMIN"] },
    { label: "User Management", icon: "bi-person-gear", href: "pages/users.html", roles: ["ADMIN"] },
    { label: "Settings", icon: "bi-sliders", href: "pages/settings.html", roles: ["ADMIN"] },
    { label: "Responder Console", icon: "bi-shield-check", href: "pages/responder-dashboard.html", roles: ["RESPONDER"] },
    { label: "Notifications", icon: "bi-bell", href: "pages/notifications.html", roles: ["ADMIN", "OPERATOR", "RESPONDER"] }
];

export function initNavigation(user, pageTitle, onSearch = null) {
    const prefix = getRootPrefix();
    const sidebar = document.getElementById("dsSidebar");
    const topbar = document.getElementById("dsTopbar");
    const currentPath = window.location.pathname;

    if (sidebar) {
        sidebar.textContent = "";
        const brand = createEl("a", "ds-sidebar-brand");
        brand.href = user.role === "RESPONDER" ? `${prefix}pages/responder-dashboard.html` : `${prefix}dashboard.html`;
        brand.appendChild(createEl("span", "ds-brand-dot"));
        brand.appendChild(createEl("span", "ds-brand-text", APP_CONFIG.APP_NAME));
        sidebar.appendChild(brand);

        const nav = createEl("nav", "ds-sidebar-nav");
        NAV_ITEMS.filter(item => item.roles.includes(user.role)).forEach(item => {
            const link = createEl("a", "ds-nav-link");
            link.href = `${prefix}${item.href}`;
            if (currentPath.endsWith(item.href)) {
                link.classList.add("active");
            }
            const icon = createEl("i", `bi ${item.icon}`);
            const label = createEl("span", "ds-nav-label", item.label);
            link.appendChild(icon);
            link.appendChild(label);
            nav.appendChild(link);
        });
        sidebar.appendChild(nav);
    }

    if (topbar) {
        topbar.textContent = "";

        const left = createEl("div", "d-flex align-items-center gap-3");
        const toggleBtn = createEl("button", "btn btn-sm btn-ds-outline");
        toggleBtn.type = "button";
        toggleBtn.setAttribute("aria-label", "Toggle navigation");
        toggleBtn.appendChild(createEl("i", "bi bi-list"));
        toggleBtn.addEventListener("click", () => {
            if (!sidebar) return;
            if (window.innerWidth < 992) {
                sidebar.classList.toggle("mobile-open");
            } else {
                sidebar.classList.toggle("collapsed");
            }
        });
        left.appendChild(toggleBtn);
        left.appendChild(createEl("h1", "h6 mb-0 fw-bold", pageTitle));

        const right = createEl("div", "d-flex align-items-center gap-3");

        if (onSearch) {
            const searchInput = createEl("input", "form-control form-control-sm d-none d-md-block");
            searchInput.type = "search";
            searchInput.placeholder = "Search...";
            searchInput.style.width = "190px";
            searchInput.addEventListener("input", (e) => onSearch(e.target.value));
            right.appendChild(searchInput);
        }

        const clock = createEl("span", "small text-ds-secondary d-none d-lg-inline", new Date().toLocaleTimeString());
        setInterval(() => { clock.textContent = new Date().toLocaleTimeString(); }, 1000);
        right.appendChild(clock);

        const notifLink = createEl("a", "btn btn-sm btn-ds-outline position-relative");
        notifLink.href = `${prefix}pages/notifications.html`;
        notifLink.setAttribute("aria-label", "Notifications");
        notifLink.appendChild(createEl("i", "bi bi-bell"));
        right.appendChild(notifLink);

        const userBadge = createEl("div", "d-flex align-items-center gap-2");
        userBadge.appendChild(createEl("span", "small fw-semibold d-none d-sm-inline", user.fullName));
        userBadge.appendChild(createEl("span", "ds-badge ds-badge-emerald", user.role));
        right.appendChild(userBadge);

        const logoutBtn = createEl("button", "btn btn-sm btn-ds-outline", "Logout");
        logoutBtn.type = "button";
        logoutBtn.addEventListener("click", () => logout());
        right.appendChild(logoutBtn);

        topbar.appendChild(left);
        topbar.appendChild(right);
    }
}

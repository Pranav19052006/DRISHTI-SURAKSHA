import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR", "RESPONDER"]);
    if (!user) return;
    initNavigation(user, "Notification Centre");

    document.getElementById("markAllReadBtn").addEventListener("click", markAllRead);
    await loadNotifications();
}

async function loadNotifications() {
    const tbody = document.getElementById("notifTableBody");
    try {
        const [listRes, countRes] = await Promise.all([
            api.get("/notifications?size=50"),
            api.get("/notifications/unread-count")
        ]);

        const items = (listRes.data && listRes.data.content) ? listRes.data.content : [];
        const unread = countRes.data ? countRes.data.unreadCount : 0;
        document.getElementById("notifUnreadSummary").textContent = `${unread} unread notification(s)`;

        tbody.textContent = "";
        if (!items.length) {
            const tr = createEl("tr");
            const td = createEl("td", "text-center py-4 text-ds-secondary", "No notifications found.");
            td.colSpan = 6;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        items.forEach(n => {
            const tr = createEl("tr");
            tr.appendChild(createEl("td", "fw-semibold small", n.alertType));
            tr.appendChild(createEl("td", "small", n.message));

            const incTd = createEl("td");
            const a = createEl("a", "fw-semibold small", n.incidentCode);
            a.href = `incident-details.html?id=${encodeURIComponent(n.incidentId)}`;
            incTd.appendChild(a);
            tr.appendChild(incTd);

            const stTd = createEl("td");
            stTd.appendChild(createEl("span", statusBadgeClass(n.alertStatus), n.alertStatus));
            tr.appendChild(stTd);

            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(n.createdAt)));

            const actTd = createEl("td");
            if (n.alertStatus !== "ACKNOWLEDGED") {
                const btn = createEl("button", "btn btn-sm btn-ds-outline", "Mark Read");
                btn.addEventListener("click", () => markOneRead(n.id));
                actTd.appendChild(btn);
            } else {
                actTd.appendChild(createEl("span", "small text-ds-secondary", "Read"));
            }
            tr.appendChild(actTd);
            tbody.appendChild(tr);
        });
    } catch (err) {
        const box = document.getElementById("notifAlert");
        box.className = "alert alert-danger";
        box.textContent = err.message;
        box.classList.remove("d-none");
    }
}

async function markOneRead(id) {
    await api.put(`/notifications/${id}/read`, {});
    await loadNotifications();
}

async function markAllRead() {
    await api.put("/notifications/read-all", {});
    await loadNotifications();
}

init();

/* ============================================================================
   DRISHTI SURAKSHA — Command Centre Overview (Admin / Operator Dashboard)
   ============================================================================ */

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let severityChart = null;
let typeChart = null;
let cachedRecent = [];

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;

    initNavigation(user, "Command Centre Overview", (query) => {
        renderRecentIncidents(cachedRecent.filter(inc =>
            inc.incidentCode.toLowerCase().includes(query.toLowerCase()) ||
            inc.incidentType.toLowerCase().includes(query.toLowerCase())
        ));
    });

    await loadDashboard();
}

async function loadDashboard() {
    const alertBox = document.getElementById("dashboardAlert");
    try {
        const [summaryRes, sevRes, typeRes, recentRes, notifRes, callsRes] = await Promise.all([
            api.get("/dashboard/summary"),
            api.get("/dashboard/incidents-by-severity"),
            api.get("/dashboard/incidents-by-type"),
            api.get("/dashboard/recent-incidents"),
            api.get("/notifications?size=4").catch(() => ({ data: { content: [] } })),
            api.get("/calls?page=0&size=4").catch(() => ({ data: { content: [] } }))
        ]);

        const s = summaryRes.data;
        document.getElementById("kpiTotal").textContent = s.totalIncidents;
        document.getElementById("kpiPending").textContent = s.pendingVerification;
        document.getElementById("kpiActive").textContent = s.activeIncidents;
        document.getElementById("kpiResolved").textContent = s.resolvedIncidents;
        document.getElementById("kpiCameras").textContent = s.onlineCameras;
        document.getElementById("kpiTeams").textContent = s.availableResponseTeams;

        renderCharts(sevRes.data || {}, typeRes.data || {});
        cachedRecent = recentRes.data || [];
        renderRecentIncidents(cachedRecent);
        renderRecentActivity(
            (notifRes.data && notifRes.data.content) ? notifRes.data.content : [],
            (callsRes.data && callsRes.data.content) ? callsRes.data.content : []
        );
    } catch (err) {
        alertBox.textContent = err.message;
        alertBox.classList.remove("d-none");
    }
}

function renderCharts(sevData, typeData) {
    const sevCtx = document.getElementById("severityChart");
    const typeCtx = document.getElementById("typeChart");

    if (severityChart) severityChart.destroy();
    severityChart = new Chart(sevCtx, {
        type: "doughnut",
        data: {
            labels: Object.keys(sevData),
            datasets: [{
                data: Object.values(sevData),
                backgroundColor: ["#23875A", "#E5A13B", "#C73C3C", "#356B50"]
            }]
        },
        options: { responsive: true, plugins: { legend: { position: "bottom" } } }
    });

    if (typeChart) typeChart.destroy();
    typeChart = new Chart(typeCtx, {
        type: "bar",
        data: {
            labels: Object.keys(typeData),
            datasets: [{
                label: "Incidents",
                data: Object.values(typeData),
                backgroundColor: "#23875A",
                borderRadius: 4
            }]
        },
        options: {
            responsive: true,
            plugins: { legend: { display: false } },
            scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
        }
    });
}

function renderRecentIncidents(items) {
    const tbody = document.getElementById("recentIncidentsBody");
    tbody.textContent = "";

    if (!items.length) {
        const tr = createEl("tr");
        const td = createEl("td", "text-center text-ds-secondary py-4", "No incidents recorded yet.");
        td.colSpan = 6;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    items.forEach(inc => {
        const tr = createEl("tr");
        tr.appendChild(createEl("td", "fw-semibold", inc.incidentCode));
        tr.appendChild(createEl("td", "", inc.incidentType));

        const sevTd = createEl("td");
        sevTd.appendChild(createEl("span", statusBadgeClass(inc.severity), inc.severity));
        tr.appendChild(sevTd);

        tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(inc.detectedAt)));

        const statusTd = createEl("td");
        statusTd.appendChild(createEl("span", statusBadgeClass(inc.status), inc.status));
        tr.appendChild(statusTd);

        const actionTd = createEl("td");
        const link = createEl("a", "btn btn-sm btn-ds-outline", "Inspect");
        link.href = `pages/incident-details.html?id=${encodeURIComponent(inc.id)}`;
        actionTd.appendChild(link);
        tr.appendChild(actionTd);

        tbody.appendChild(tr);
    });
}

function renderRecentActivity(notifs, calls) {
    const feed = document.getElementById("recentActivityFeed");
    if (!feed) return;
    feed.textContent = "";

    const entries = [];
    notifs.forEach(n => entries.push({
        title: n.alertType || "ALERT",
        detail: n.message || "",
        time: n.createdAt
    }));
    calls.forEach(c => entries.push({
        title: `CALL (${c.contactCategory})`,
        detail: `${c.contactNumber || "-"} • ${c.callStatus}`,
        time: c.attemptedAt
    }));

    if (!entries.length) {
        feed.appendChild(createEl("div", "text-center py-3 text-ds-secondary", "No recent alerts or outgoing calls."));
        return;
    }

    entries.slice(0, 6).forEach(item => {
        const box = createEl("div", "border rounded p-2");
        box.appendChild(createEl("div", "fw-semibold text-dark", item.title));
        box.appendChild(createEl("div", "text-ds-secondary", item.detail));
        box.appendChild(createEl("div", "text-ds-secondary", formatUtcDate(item.time)));
        feed.appendChild(box);
    });
}

init();

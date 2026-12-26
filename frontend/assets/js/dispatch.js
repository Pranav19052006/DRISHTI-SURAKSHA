/* ============================================================================
   DRISHTI SURAKSHA — Simulated Emergency Dispatch Coordination
   ============================================================================ */

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let currentUser = null;
let verifiedIncidents = [];

async function init() {
    currentUser = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!currentUser) return;

    initNavigation(currentUser, "Simulated Dispatch Coordination");

    document.getElementById("dispatchIncidentSelect").addEventListener("change", updateSuggestedTeamHint);
    document.getElementById("createDispatchForm").addEventListener("submit", handleCreateDispatch);

    await refreshAll();
}

async function refreshAll() {
    await Promise.all([loadVerifiedIncidents(), loadAvailableTeams(), loadDispatches()]);
}

async function loadVerifiedIncidents() {
    const select = document.getElementById("dispatchIncidentSelect");
    select.textContent = "";
    try {
        const res = await api.get("/incidents/status/VERIFIED?size=50");
        verifiedIncidents = (res.data && res.data.content) ? res.data.content : [];
        if (!verifiedIncidents.length) {
            select.appendChild(createEl("option", "", "No VERIFIED incidents awaiting dispatch"));
            return;
        }
        verifiedIncidents.forEach(inc => {
            const opt = createEl("option", "", `${inc.incidentCode} (${inc.incidentType} - ${inc.severity})`);
            opt.value = inc.id;
            select.appendChild(opt);
        });
        updateSuggestedTeamHint();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function updateSuggestedTeamHint() {
    const id = Number(document.getElementById("dispatchIncidentSelect").value);
    const hint = document.getElementById("suggestedTeamHint");
    if (!id) {
        hint.textContent = "";
        return;
    }
    try {
        const res = await api.get(`/response-teams/recommend/${id}`);
        const rec = res.data;
        hint.textContent = `Recommended simulated unit type: ${rec.recommendedTeamType} (${(rec.availableMatchingTeams || []).length} available)`;
    } catch {
        hint.textContent = "";
    }
}

async function loadAvailableTeams() {
    const select = document.getElementById("dispatchTeamSelect");
    select.textContent = "";
    try {
        const res = await api.get("/response-teams/available");
        const teams = res.data || [];
        if (!teams.length) {
            select.appendChild(createEl("option", "", "No AVAILABLE response teams"));
            return;
        }
        teams.forEach(t => {
            const opt = createEl("option", "", `${t.teamName} [${t.teamType}]`);
            opt.value = t.id;
            select.appendChild(opt);
        });
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function loadDispatches() {
    const tbody = document.getElementById("dispatchTableBody");
    try {
        const res = await api.get("/dispatch?size=30");
        const items = (res.data && res.data.content) ? res.data.content : [];
        tbody.textContent = "";

        if (!items.length) {
            const tr = createEl("tr");
            const td = createEl("td", "text-center py-4 text-ds-secondary", "No simulated dispatches recorded.");
            td.colSpan = 6;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        items.forEach(d => {
            const tr = createEl("tr");
            tr.appendChild(createEl("td", "fw-semibold", `#${d.id}`));
            tr.appendChild(createEl("td", "", d.incidentCode));
            tr.appendChild(createEl("td", "", d.teamName));
            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(d.requestTime)));

            const stTd = createEl("td");
            stTd.appendChild(createEl("span", statusBadgeClass(d.dispatchStatus), d.dispatchStatus));
            tr.appendChild(stTd);

            const actTd = createEl("td", "d-flex flex-wrap gap-1");
            if (d.dispatchStatus === "REQUESTED") {
                actTd.appendChild(actionBtn("Approve", "btn-ds-primary", () => runAction(`/dispatch/${d.id}/approve`)));
                actTd.appendChild(actionBtn("Assign", "btn-ds-outline", () => runAction(`/dispatch/${d.id}/assign/${d.teamId}`)));
            } else if (d.dispatchStatus === "APPROVED") {
                actTd.appendChild(actionBtn("Assign", "btn-ds-primary", () => runAction(`/dispatch/${d.id}/assign/${d.teamId}`)));
            }
            if (d.dispatchStatus !== "COMPLETED" && d.dispatchStatus !== "CANCELLED") {
                actTd.appendChild(actionBtn("Cancel", "btn-ds-danger", () => runAction(`/dispatch/${d.id}/cancel`)));
            }
            tr.appendChild(actTd);
            tbody.appendChild(tr);
        });
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function actionBtn(label, cls, handler) {
    const btn = createEl("button", `btn btn-sm ${cls}`, label);
    btn.type = "button";
    btn.addEventListener("click", handler);
    return btn;
}

async function runAction(path) {
    try {
        await api.patch(path, {});
        showAlert("success", "Simulated dispatch updated.");
        await refreshAll();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function handleCreateDispatch(e) {
    e.preventDefault();
    const incidentId = Number(document.getElementById("dispatchIncidentSelect").value);
    const teamId = Number(document.getElementById("dispatchTeamSelect").value);
    const dispatchNotes = document.getElementById("dispatchNotes").value.trim();

    if (!incidentId || !teamId) {
        showAlert("danger", "Select a verified incident and an available response team.");
        return;
    }

    try {
        await api.post("/dispatch", {
            incidentId,
            teamId,
            requestedByUserId: currentUser.id,
            dispatchNotes
        });
        document.getElementById("dispatchNotes").value = "";
        showAlert("success", "Simulated dispatch request created.");
        await refreshAll();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function showAlert(type, message) {
    const box = document.getElementById("dispatchAlert");
    box.className = `alert alert-${type}`;
    box.textContent = message;
    box.classList.remove("d-none");
}

init();

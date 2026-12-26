import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate } from "./config.js";
import { initNavigation } from "./navigation.js";

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;
    initNavigation(user, "Evidence Vault");

    document.getElementById("loadEvidenceBtn").addEventListener("click", loadEvidence);
    await loadIncidentsDropdown();
}

async function loadIncidentsDropdown() {
    const select = document.getElementById("evidenceIncidentSelect");
    try {
        const res = await api.get("/incidents?size=50");
        const items = (res.data && res.data.content) ? res.data.content : [];
        select.textContent = "";
        if (!items.length) {
            select.appendChild(createEl("option", "", "No incidents available"));
            return;
        }
        items.forEach(inc => {
            const opt = createEl("option", "", `${inc.incidentCode} (${inc.incidentType})`);
            opt.value = inc.id;
            select.appendChild(opt);
        });
        await loadEvidence();
    } catch (err) {
        const box = document.getElementById("evidenceAlert");
        box.className = "alert alert-danger";
        box.textContent = err.message;
        box.classList.remove("d-none");
    }
}

async function loadEvidence() {
    const incidentId = document.getElementById("evidenceIncidentSelect").value;
    if (!incidentId) return;

    const tbody = document.getElementById("evidenceTableBody");
    try {
        const res = await api.get(`/incidents/${encodeURIComponent(incidentId)}/evidence`);
        const items = res.data || [];
        tbody.textContent = "";

        if (!items.length) {
            const tr = createEl("tr");
            const td = createEl("td", "text-center py-4 text-ds-secondary", "No evidence metadata for this incident.");
            td.colSpan = 6;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        items.forEach(ev => {
            const tr = createEl("tr");
            tr.appendChild(createEl("td", "", `#${ev.id}`));
            tr.appendChild(createEl("td", "fw-semibold", ev.fileName));
            tr.appendChild(createEl("td", "", ev.fileType));
            tr.appendChild(createEl("td", "", `${ev.fileSize} bytes`));
            tr.appendChild(createEl("td", "small text-ds-secondary", ev.filePath));
            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(ev.uploadedAt)));
            tbody.appendChild(tr);
        });
    } catch (err) {
        const box = document.getElementById("evidenceAlert");
        box.className = "alert alert-danger";
        box.textContent = err.message;
        box.classList.remove("d-none");
    }
}

init();

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let currentUser = null;

async function init() {
    currentUser = await requireAuth(["RESPONDER"]);
    if (!currentUser) return;
    initNavigation(currentUser, "Responder Console");
    await loadMyDispatches();
}

async function loadMyDispatches() {
    const container = document.getElementById("responderDispatchList");
    try {
        const res = await api.get("/dispatch/my?size=20");
        const items = (res.data && res.data.content) ? res.data.content : [];
        container.textContent = "";

        if (!items.length) {
            container.appendChild(createEl("div", "col-12 text-center py-5 text-ds-secondary", "No simulated dispatches currently assigned to your unit."));
            return;
        }

        items.forEach(d => {
            const col = createEl("div", "col-md-6");
            const card = createEl("div", "ds-card p-3 h-100");

            const top = createEl("div", "d-flex justify-content-between align-items-center mb-2");
            top.appendChild(createEl("div", "fw-bold", `${d.incidentCode} • Dispatch #${d.id}`));
            top.appendChild(createEl("span", statusBadgeClass(d.dispatchStatus), d.dispatchStatus));
            card.appendChild(top);

            card.appendChild(createEl("div", "small mb-1", `Unit: ${d.teamName}`));
            card.appendChild(createEl("div", "small text-ds-secondary mb-2", `Requested: ${formatUtcDate(d.requestTime)}`));
            if (d.dispatchNotes) {
                card.appendChild(createEl("p", "small bg-light p-2 rounded mb-2", d.dispatchNotes));
            }

            const noteInput = createEl("input", "form-control form-control-sm mb-2");
            noteInput.type = "text";
            noteInput.placeholder = "Add responder progress notes (optional)...";

            const btnGroup = createEl("div", "d-grid gap-2 d-sm-flex");
            if (d.dispatchStatus === "TEAM_ASSIGNED") {
                btnGroup.appendChild(statusBtn("Mark En Route", "btn-ds-warning", () => updateProgress(d.id, "EN_ROUTE", noteInput.value)));
            }
            if (d.dispatchStatus === "EN_ROUTE") {
                btnGroup.appendChild(statusBtn("Mark Arrived", "btn-ds-primary", () => updateProgress(d.id, "ARRIVED", noteInput.value)));
            }
            if (d.dispatchStatus === "ARRIVED" || d.dispatchStatus === "EN_ROUTE") {
                btnGroup.appendChild(statusBtn("Mark Completed", "btn-ds-primary", () => updateProgress(d.id, "COMPLETED", noteInput.value)));
            }
            card.appendChild(noteInput);
            card.appendChild(btnGroup);
            col.appendChild(card);
            container.appendChild(col);
        });
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function statusBtn(label, cls, handler) {
    const btn = createEl("button", `btn ${cls} flex-fill`, label);
    btn.type = "button";
    btn.addEventListener("click", handler);
    return btn;
}

async function updateProgress(dispatchId, dispatchStatus, notes = "") {
    try {
        await api.patch(`/dispatch/${dispatchId}/status`, {
            dispatchStatus,
            updatedByUserId: currentUser.id,
            remarks: notes && notes.trim() ? notes.trim() : `Responder updated status to ${dispatchStatus}`
        });
        showAlert("success", `Dispatch #${dispatchId} updated to ${dispatchStatus}.`);
        await loadMyDispatches();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function showAlert(type, msg) {
    const box = document.getElementById("responderAlert");
    box.className = `alert alert-${type}`;
    box.textContent = msg;
    box.classList.remove("d-none");
}

init();

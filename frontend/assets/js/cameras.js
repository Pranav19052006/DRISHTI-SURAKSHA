import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let user = null;

async function init() {
    user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;
    initNavigation(user, "Camera Management");

    if (user.role === "ADMIN") {
        document.getElementById("cameraFormCol").classList.remove("d-none");
        document.getElementById("cameraTableCol").className = "col-lg-8";
        document.getElementById("registerCameraForm").addEventListener("submit", handleRegister);
    }
    await loadCameras();
}

async function loadCameras() {
    const tbody = document.getElementById("camerasTableBody");
    try {
        const res = await api.get("/cameras?size=50");
        const items = (res.data && res.data.content) ? res.data.content : [];
        tbody.textContent = "";

        if (!items.length) {
            const tr = createEl("tr");
            const td = createEl("td", "text-center py-4 text-ds-secondary", "No cameras registered.");
            td.colSpan = 7;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        items.forEach(cam => {
            const tr = createEl("tr");
            tr.appendChild(createEl("td", "", `#${cam.id}`));
            tr.appendChild(createEl("td", "fw-semibold", cam.cameraCode));
            tr.appendChild(createEl("td", "", cam.cameraName));
            tr.appendChild(createEl("td", "small", cam.locationName));

            const stTd = createEl("td");
            stTd.appendChild(createEl("span", statusBadgeClass(cam.cameraStatus), cam.cameraStatus));
            tr.appendChild(stTd);

            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(cam.updatedAt)));

            const actTd = createEl("td", "d-flex gap-1");
            if (user.role === "ADMIN") {
                ["ONLINE", "OFFLINE", "MAINTENANCE"].forEach(st => {
                    if (cam.cameraStatus !== st) {
                        const btn = createEl("button", "btn btn-sm btn-ds-outline", st);
                        btn.addEventListener("click", () => updateStatus(cam.id, st));
                        actTd.appendChild(btn);
                    }
                });
            }
            tr.appendChild(actTd);
            tbody.appendChild(tr);
        });
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function handleRegister(e) {
    e.preventDefault();
    try {
        await api.post("/cameras", {
            cameraName: document.getElementById("camName").value.trim(),
            cameraCode: document.getElementById("camCode").value.trim(),
            locationName: document.getElementById("camLocation").value.trim(),
            latitude: Number(document.getElementById("camLat").value),
            longitude: Number(document.getElementById("camLng").value),
            streamUrl: document.getElementById("camStream").value.trim() || null
        });
        e.target.reset();
        showAlert("success", "Camera registered.");
        await loadCameras();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function updateStatus(id, cameraStatus) {
    try {
        await api.patch(`/cameras/${id}/status`, { cameraStatus });
        showAlert("success", "Camera status updated.");
        await loadCameras();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function showAlert(type, msg) {
    const box = document.getElementById("camerasAlert");
    box.className = `alert alert-${type}`;
    box.textContent = msg;
    box.classList.remove("d-none");
}

init();

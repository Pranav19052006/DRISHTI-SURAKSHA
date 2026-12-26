import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let allDetections = [];

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;
    initNavigation(user, "AI Intelligence Centre");

    document.getElementById("aiAnalyzeForm").addEventListener("submit", handleAnalyze);
    document.getElementById("applyAiFilterBtn").addEventListener("click", renderDetections);

    await Promise.all([checkAiHealth(), loadCamerasDropdown(), loadDetections()]);
}

async function checkAiHealth() {
    const badge = document.getElementById("aiServiceBadge");
    try {
        const res = await api.get("/ai/health");
        const st = res.data.aiServiceStatus;
        badge.className = statusBadgeClass(st === "AVAILABLE" ? "ONLINE" : "OFFLINE");
        badge.textContent = `Python AI: ${st}`;
    } catch {
        badge.className = "ds-badge ds-badge-critical";
        badge.textContent = "Python AI: UNAVAILABLE";
    }
}

async function loadCamerasDropdown() {
    const select = document.getElementById("aiCameraSelect");
    try {
        const res = await api.get("/cameras?size=50");
        const cams = (res.data && res.data.content) ? res.data.content : [];
        cams.forEach(c => {
            const opt = createEl("option", "", `${c.cameraCode} - ${c.cameraName}`);
            opt.value = c.id;
            select.appendChild(opt);
        });
    } catch {
        // Keep optional dropdown empty if cameras fail to load
    }
}

async function handleAnalyze(e) {
    e.preventDefault();
    const fileInput = document.getElementById("aiFileInput");
    if (!fileInput.files.length) return;

    const mediaType = document.getElementById("aiMediaType").value;
    const cameraId = document.getElementById("aiCameraSelect").value;
    const formData = new FormData();
    formData.append("file", fileInput.files[0]);
    if (cameraId) formData.append("cameraId", cameraId);

    const btn = document.getElementById("aiSubmitBtn");
    btn.disabled = true;
    btn.textContent = "Analyzing...";

    try {
        const endpoint = mediaType === "video" ? "/ai/analyze/video" : "/ai/analyze/image";
        const res = await api.upload(endpoint, formData);
        const s = res.data;
        showAlert("success", `Analysis complete: ${s.totalObservations} observation(s), ${s.savedDetections} saved to DB.`);
        fileInput.value = "";
        await loadDetections();
    } catch (err) {
        showAlert("danger", err.message);
    } finally {
        btn.disabled = false;
        btn.textContent = "Analyze";
    }
}

async function loadDetections() {
    try {
        const res = await api.get("/ai/detections?size=50");
        allDetections = (res.data && res.data.content) ? res.data.content : [];
        renderDetections();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function renderDetections() {
    const tbody = document.getElementById("aiTableBody");
    const typeFilter = document.getElementById("filterDetType").value.trim().toUpperCase();
    const minConf = Number(document.getElementById("filterMinConf").value || 0);

    const filtered = allDetections.filter(d => {
        const pct = Math.round(Number(d.confidenceScore) * 100);
        const matchesType = !typeFilter || d.detectionType.toUpperCase().includes(typeFilter);
        return matchesType && pct >= minConf;
    });

    tbody.textContent = "";
    if (!filtered.length) {
        const tr = createEl("tr");
        const td = createEl("td", "text-center py-4 text-ds-secondary", "No AI detections match the filter.");
        td.colSpan = 7;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    filtered.forEach(det => {
        const tr = createEl("tr");
        tr.appendChild(createEl("td", "", `#${det.id}`));
        tr.appendChild(createEl("td", "", `Camera #${det.cameraId}`));
        tr.appendChild(createEl("td", "fw-semibold", det.detectionType));
        tr.appendChild(createEl("td", "small", det.modelName));

        const pct = Math.round(Number(det.confidenceScore) * 100);
        const scoreTd = createEl("td");
        const prog = createEl("div", "progress");
        prog.style.height = "8px";
        const bar = createEl("div", "progress-bar bg-success");
        bar.style.width = `${pct}%`;
        prog.appendChild(bar);
        scoreTd.appendChild(prog);
        scoreTd.appendChild(createEl("div", "small text-ds-secondary mt-1", `${pct}% model score`));
        tr.appendChild(scoreTd);

        tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(det.detectedAt)));

        const incTd = createEl("td");
        if (det.incidentId) {
            const a = createEl("a", "fw-semibold", `Incident #${det.incidentId}`);
            a.href = `incident-details.html?id=${encodeURIComponent(det.incidentId)}`;
            incTd.appendChild(a);
        } else {
            incTd.appendChild(createEl("span", "text-ds-secondary small", "Observation Only"));
        }
        tr.appendChild(incTd);
        tbody.appendChild(tr);
    });
}

function showAlert(type, msg) {
    const box = document.getElementById("aiAlert");
    box.className = `alert alert-${type}`;
    box.textContent = msg;
    box.classList.remove("d-none");
}

init();

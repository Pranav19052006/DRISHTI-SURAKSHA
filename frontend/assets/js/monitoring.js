/* ============================================================================
   DRISHTI SURAKSHA — Live CCTV Monitoring & AI Activity Feed
   ============================================================================ */

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let allCameras = [];
let activeFilter = "ALL";
let mobilePollTimer = null;
let lastNotifiedAlertTs = null;
let sirenMuted = false;
let audioCtx = null;
const AI_STREAM_BASE = window.__DRISHTI_AI_URL__ || "http://127.0.0.1:8000";

function playEmergencySiren() {
    if (sirenMuted) return;
    try {
        const Ctx = window.AudioContext || window.webkitAudioContext;
        if (!Ctx) return;
        if (!audioCtx) audioCtx = new Ctx();
        if (audioCtx.state === "suspended") audioCtx.resume();

        const now = audioCtx.currentTime;
        const freqs = [880, 660, 880, 660];
        freqs.forEach((f, idx) => {
            const osc = audioCtx.createOscillator();
            const gain = audioCtx.createGain();
            osc.type = "sine";
            osc.frequency.setValueAtTime(f, now + idx * 0.18);
            gain.gain.setValueAtTime(0.25, now + idx * 0.18);
            gain.gain.exponentialRampToValueAtTime(0.01, now + (idx + 1) * 0.18);
            osc.connect(gain);
            gain.connect(audioCtx.destination);
            osc.start(now + idx * 0.18);
            osc.stop(now + (idx + 1) * 0.18);
        });
    } catch (_) {
        // Ignore browser autoplay restrictions if user has not interacted yet
    }
}

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;

    initNavigation(user, "Live Monitoring Centre", (query) => {
        renderCameras(query);
    });

    document.querySelectorAll(".filter-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            document.querySelectorAll(".filter-btn").forEach(b => {
                b.classList.remove("btn-ds-primary");
                b.classList.add("btn-ds-outline");
            });
            btn.classList.remove("btn-ds-outline");
            btn.classList.add("btn-ds-primary");
            activeFilter = btn.dataset.status;
            renderCameras("");
        });
    });

    bindMobileCameraControls();
    await Promise.all([loadCameras(), loadAiDetections(), refreshMobileCameraStatus()]);
}

function showMonitoringAlert(type, message) {
    const alertBox = document.getElementById("monitoringAlert");
    alertBox.className = `alert alert-${type}`;
    alertBox.textContent = message;
    alertBox.classList.remove("d-none");
}

function bindMobileCameraControls() {
    document.getElementById("btnUseWebcam")?.addEventListener("click", () => {
        const urlInput = document.getElementById("mobileStreamUrl");
        if (urlInput) urlInput.value = "webcam://0";
        connectMobileCamera();
    });
    document.getElementById("btnEnableBrowserNotifs")?.addEventListener("click", async () => {
        if (!("Notification" in window)) {
            showMonitoringAlert("warning", "Browser notifications are not supported in this browser.");
            return;
        }
        const perm = await Notification.requestPermission();
        showMonitoringAlert(perm === "granted" ? "success" : "warning", `Browser notifications: ${perm}`);
    });
    document.getElementById("btnToggleSiren")?.addEventListener("click", (e) => {
        sirenMuted = !sirenMuted;
        const btn = e.currentTarget;
        btn.innerHTML = sirenMuted
            ? '<i class="bi bi-volume-mute me-1"></i>Siren: MUTED'
            : '<i class="bi bi-volume-up me-1"></i>Siren: ON';
        if (!sirenMuted) playEmergencySiren();
    });
    document.getElementById("btnConnectMobile")?.addEventListener("click", connectMobileCamera);
    document.getElementById("btnReconnectMobile")?.addEventListener("click", connectMobileCamera);
    document.getElementById("btnAddCamera")?.addEventListener("click", addCameraRecord);

    async function addCameraRecord() {
        const cameraName = document.getElementById("mobileCameraName")?.value.trim();
        const locationName = document.getElementById("mobileCameraLocation")?.value.trim() || "Local Camera Feed";
        const streamUrl = document.getElementById("mobileStreamUrl")?.value.trim();
        if (!cameraName || !streamUrl) {
            showMonitoringAlert("warning", "Enter both Camera Name and Stream URL to add a camera.");
            return;
        }
        try {
            const res = await api.post("/cameras", {
                cameraName,
                cameraCode: `CAM-${Date.now().toString().slice(-5)}`,
                locationName,
                latitude: 28.6139,
                longitude: 77.2090,
                streamUrl,
                cameraStatus: "ONLINE"
            });
            const created = res.data || {};
            if (created.id) {
                const idInput = document.getElementById("mobileCameraId");
                if (idInput) idInput.value = created.id;
            }
            showMonitoringAlert("success", `Camera "${cameraName}" added (ID #${created.id || "?"}).`);
            await loadCameras();
        } catch (err) {
            showMonitoringAlert("danger", err.message);
        }
    }

    async function connectMobileCamera() {
        const streamUrl = document.getElementById("mobileStreamUrl").value.trim();
        const cameraId = Number(document.getElementById("mobileCameraId").value) || 1;
        if (!streamUrl) {
            showMonitoringAlert("warning", "Please enter a valid mobile camera stream URL.");
            return;
        }
        try {
            const res = await api.post("/ai/camera/connect", { stream_url: streamUrl, camera_id: cameraId });
            updateMobileCameraUi(res.data || {});
            showMonitoringAlert("success", "Mobile camera connected.");
        } catch (err) {
            showMonitoringAlert("danger", err.message);
        }
    }

    document.getElementById("btnTurnOffWebcam")?.addEventListener("click", disconnectMobileCamera);
    document.getElementById("btnDisconnectMobile")?.addEventListener("click", disconnectMobileCamera);

    async function disconnectMobileCamera() {
        try {
            const res = await api.post("/ai/camera/disconnect", {});
            updateMobileCameraUi(res.data || {});
            showMonitoringAlert("info", "Camera turned off and disconnected.");
        } catch (err) {
            showMonitoringAlert("danger", err.message);
        }
    }

    document.getElementById("btnStartAiMonitoring")?.addEventListener("click", async () => {
        try {
            const res = await api.post("/ai/camera/monitoring/start", {});
            updateMobileCameraUi(res.data || {});
            showMonitoringAlert("success", "AI monitoring started on mobile camera feed.");
        } catch (err) {
            showMonitoringAlert("danger", err.message);
        }
    });

    document.getElementById("btnStopAiMonitoring")?.addEventListener("click", async () => {
        try {
            const res = await api.post("/ai/camera/monitoring/stop", {});
            updateMobileCameraUi(res.data || {});
            showMonitoringAlert("info", "AI monitoring stopped.");
        } catch (err) {
            showMonitoringAlert("danger", err.message);
        }
    });

    document.getElementById("btnRefreshMobileStatus")?.addEventListener("click", refreshMobileCameraStatus);
}

async function refreshMobileCameraStatus() {
    try {
        const res = await api.get("/ai/camera/status");
        updateMobileCameraUi(res.data || {});
    } catch (_) {
        // AI service may be offline; keep UI non-fatal
    }
}

function updateMobileCameraUi(status) {
    const camBadge = document.getElementById("mobileCamBadge");
    const aiBadge = document.getElementById("mobileAiBadge");
    const infoBox = document.getElementById("mobileCamInfo");
    const img = document.getElementById("mobileMjpegImg");
    const placeholder = document.getElementById("mobileStreamPlaceholder");

    if (!camBadge || !aiBadge) return;

    const connected = Boolean(status.connected);
    const monitoring = Boolean(status.monitoring_active);

    camBadge.className = connected ? "badge text-bg-success" : "badge text-bg-secondary";
    camBadge.textContent = connected ? "CAMERA CONNECTED" : "CAMERA DISCONNECTED";

    aiBadge.className = monitoring ? "badge text-bg-warning" : "badge text-bg-secondary";
    aiBadge.textContent = monitoring ? "AI MONITORING ACTIVE" : "AI MONITORING IDLE";

    if (connected) {
        if (!img.dataset.streaming) {
            img.src = `${AI_STREAM_BASE}/api/v1/ai/camera/stream?t=${Date.now()}`;
            img.dataset.streaming = "1";
        }
        img.classList.remove("d-none");
        placeholder.classList.add("d-none");
    } else {
        img.removeAttribute("src");
        delete img.dataset.streaming;
        img.classList.add("d-none");
        placeholder.classList.remove("d-none");
    }

    const camName = document.getElementById("mobileCameraName")?.value.trim() || "Mobile Camera";
    const frames = status.frames_processed ?? 0;
    const detections = status.detections_emitted ?? 0;
    const lastTime = status.last_frame_at ? ` • Last Frame: ${formatUtcDate(status.last_frame_at)}` : "";
    const errText = status.last_error ? ` • Error: ${status.last_error}` : "";
    infoBox.textContent = `${camName} • Frames: ${frames} • Confirmed Detections: ${detections}${lastTime}${errText}`;

    const alerts = status.recent_alerts || [];
    if (alerts.length && alerts[0].timestamp && alerts[0].timestamp !== lastNotifiedAlertTs) {
        lastNotifiedAlertTs = alerts[0].timestamp;
        const a = alerts[0];
        const msg = `${a.detection_type} (${Math.round(Number(a.confidence) * 100)}%) — Awaiting Human Verification`;
        showMonitoringAlert("danger", `ALERT: ${msg}`);
        playEmergencySiren();
        if ("Notification" in window && Notification.permission === "granted") {
            new Notification("DRISHTI SURAKSHA Alert", { body: msg });
        }
    }

    if (monitoring && !mobilePollTimer) {
        mobilePollTimer = setInterval(() => {
            refreshMobileCameraStatus();
            loadAiDetections();
        }, 2000);
    } else if (!monitoring && mobilePollTimer) {
        clearInterval(mobilePollTimer);
        mobilePollTimer = null;
    }
}

async function loadCameras() {
    try {
        const res = await api.get("/cameras?size=50");
        allCameras = (res.data && res.data.content) ? res.data.content : [];
        renderCameras("");
    } catch (err) {
        const alertBox = document.getElementById("monitoringAlert");
        alertBox.textContent = err.message;
        alertBox.classList.remove("d-none");
    }
}

function renderCameras(searchQuery) {
    const grid = document.getElementById("cameraGrid");
    grid.textContent = "";

    const filtered = allCameras.filter(cam => {
        const matchesStatus = activeFilter === "ALL" || cam.cameraStatus === activeFilter;
        const q = searchQuery.trim().toLowerCase();
        const matchesSearch = !q || cam.cameraName.toLowerCase().includes(q) || cam.cameraCode.toLowerCase().includes(q);
        return matchesStatus && matchesSearch;
    });

    if (!filtered.length) {
        grid.appendChild(createEl("div", "col-12 text-center py-5 text-ds-secondary", "No cameras match the selected filter."));
        return;
    }

    filtered.forEach(cam => {
        const col = createEl("div", "col-md-6");
        const card = createEl("div", "ds-card p-3 h-100");

        const header = createEl("div", "d-flex justify-content-between align-items-start mb-2");
        const titleWrap = createEl("div");
        titleWrap.appendChild(createEl("div", "fw-bold small", cam.cameraName));
        titleWrap.appendChild(createEl("div", "text-ds-secondary small", `${cam.cameraCode} • ${cam.locationName}`));
        header.appendChild(titleWrap);
        header.appendChild(createEl("span", statusBadgeClass(cam.cameraStatus), cam.cameraStatus));
        card.appendChild(header);

        const preview = createEl("div", "ds-camera-preview mb-2");
        const isHttpStream = cam.streamUrl && (cam.streamUrl.startsWith("http://") || cam.streamUrl.startsWith("https://"));
        if (isHttpStream && cam.cameraStatus === "ONLINE") {
            const video = document.createElement("video");
            video.src = cam.streamUrl;
            video.controls = true;
            video.muted = true;
            video.style.width = "100%";
            video.style.height = "100%";
            preview.appendChild(video);
        } else {
            preview.appendChild(createEl("i", "bi bi-camera-video-off fs-3 mb-2"));
            preview.appendChild(createEl("div", "small fw-medium", "Live video unavailable — demo camera."));
        }
        card.appendChild(preview);

        const footer = createEl("div", "d-flex justify-content-between align-items-center small text-ds-secondary gap-2");
        footer.appendChild(createEl("span", "", `Updated: ${formatUtcDate(cam.updatedAt)}`));
        const actionsWrap = createEl("div", "d-flex align-items-center gap-2");
        if (cam.streamUrl && /^(https?|rtsp|webcam):\/\//i.test(cam.streamUrl)) {
            const monBtn = createEl("button", "btn btn-sm btn-ds-outline py-0 px-2", "Monitor");
            monBtn.type = "button";
            monBtn.addEventListener("click", () => {
                document.getElementById("mobileCameraName").value = cam.cameraName || "";
                document.getElementById("mobileStreamUrl").value = cam.streamUrl;
                document.getElementById("mobileCameraId").value = cam.id;
                document.getElementById("btnConnectMobile")?.click();
            });
            actionsWrap.appendChild(monBtn);
        }
        const link = createEl("a", "fw-semibold", "View on Map");
        link.href = "emergency-map.html";
        actionsWrap.appendChild(link);
        footer.appendChild(actionsWrap);
        card.appendChild(footer);

        col.appendChild(card);
        grid.appendChild(col);
    });
}

async function loadAiDetections() {
    const feed = document.getElementById("aiActivityFeed");
    try {
        const res = await api.get("/ai/detections?size=10");
        const items = (res.data && res.data.content) ? res.data.content : [];
        feed.textContent = "";

        if (!items.length) {
            feed.appendChild(createEl("div", "text-ds-secondary small py-3 text-center", "No AI detections recorded."));
            return;
        }

        items.forEach(det => {
            const row = createEl("div", "p-2 border rounded");
            const top = createEl("div", "d-flex justify-content-between align-items-center mb-1");
            top.appendChild(createEl("span", "fw-semibold small", det.detectionType));
            top.appendChild(createEl("span", "ds-badge ds-badge-neutral", `${Math.round(Number(det.confidenceScore) * 100)}% score`));
            row.appendChild(top);
            const label = det.incidentId ? `Linked Incident #${det.incidentId}` : "Object Observation Only";
            row.appendChild(createEl("div", "small text-ds-secondary", `Cam #${det.cameraId} • ${label}`));
            row.appendChild(createEl("div", "small text-ds-secondary", formatUtcDate(det.detectedAt)));
            feed.appendChild(row);
        });
    } catch (err) {
        feed.textContent = "";
        feed.appendChild(createEl("div", "text-danger small", err.message));
    }
}

init();

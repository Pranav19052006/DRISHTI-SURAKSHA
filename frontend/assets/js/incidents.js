/* ============================================================================
   DRISHTI SURAKSHA — Incident Management & Verification Details
   ============================================================================ */

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let currentUser = null;
let currentPage = 0;

async function init() {
    currentUser = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!currentUser) return;

    if (document.getElementById("incidentsTableBody")) {
        initNavigation(currentUser, "Incident Management");
        initListPage();
    } else if (document.getElementById("incidentDetailContainer")) {
        initNavigation(currentUser, "Incident Details & Verification");
        initDetailPage();
    }
}

function initListPage() {
    loadSummaryKpis();
    document.getElementById("applyFiltersBtn").addEventListener("click", () => {
        currentPage = 0;
        loadIncidents();
    });
    document.getElementById("resetFiltersBtn").addEventListener("click", () => {
        document.getElementById("filterStatus").value = "";
        document.getElementById("filterSeverity").value = "";
        document.getElementById("filterType").value = "";
        currentPage = 0;
        loadIncidents();
    });
    document.getElementById("prevPageBtn").addEventListener("click", () => {
        if (currentPage > 0) {
            currentPage--;
            loadIncidents();
        }
    });
    document.getElementById("nextPageBtn").addEventListener("click", () => {
        currentPage++;
        loadIncidents();
    });
    loadIncidents();
}

async function loadSummaryKpis() {
    try {
        const res = await api.get("/dashboard/summary");
        const s = res.data;
        document.getElementById("incKpiTotal").textContent = s.totalIncidents;
        document.getElementById("incKpiPending").textContent = s.pendingVerification;
        document.getElementById("incKpiVerified").textContent = s.verifiedIncidents;
        document.getElementById("incKpiActive").textContent = s.activeIncidents;
        document.getElementById("incKpiResolved").textContent = s.resolvedIncidents;
        document.getElementById("incKpiFalse").textContent = s.falseAlarms;
    } catch {
        // Non-blocking KPI bar
    }
}

async function loadIncidents() {
    const status = document.getElementById("filterStatus").value;
    const severity = document.getElementById("filterSeverity").value;
    const type = document.getElementById("filterType").value;

    let path = `/incidents?page=${currentPage}&size=10`;
    if (status) path = `/incidents/status/${encodeURIComponent(status)}?page=${currentPage}&size=10`;
    else if (severity) path = `/incidents/severity/${encodeURIComponent(severity)}?page=${currentPage}&size=10`;
    else if (type) path = `/incidents/type/${encodeURIComponent(type)}?page=${currentPage}&size=10`;

    const tbody = document.getElementById("incidentsTableBody");
    const alertBox = document.getElementById("incidentsAlert");
    alertBox.classList.add("d-none");

    try {
        const res = await api.get(path);
        const pageData = res.data;
        const items = pageData.content || [];

        tbody.textContent = "";
        if (!items.length) {
            const tr = createEl("tr");
            const td = createEl("td", "text-center py-4 text-ds-secondary", "No incidents found.");
            td.colSpan = 8;
            tr.appendChild(td);
            tbody.appendChild(tr);
        } else {
            items.forEach(inc => {
                const tr = createEl("tr");
                tr.appendChild(createEl("td", "fw-semibold", inc.incidentCode));
                tr.appendChild(createEl("td", "", inc.incidentType));
                tr.appendChild(createEl("td", "", inc.cameraCode));
                tr.appendChild(createEl("td", "small text-ds-secondary", `${inc.latitude}, ${inc.longitude}`));

                const sevTd = createEl("td");
                sevTd.appendChild(createEl("span", statusBadgeClass(inc.severity), inc.severity));
                tr.appendChild(sevTd);

                tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(inc.detectedAt)));

                const stTd = createEl("td");
                stTd.appendChild(createEl("span", statusBadgeClass(inc.status), inc.status));
                tr.appendChild(stTd);

                const actTd = createEl("td");
                const link = createEl("a", "btn btn-sm btn-ds-outline", "Details");
                link.href = `incident-details.html?id=${encodeURIComponent(inc.id)}`;
                actTd.appendChild(link);
                tr.appendChild(actTd);

                tbody.appendChild(tr);
            });
        }

        document.getElementById("incidentsPageInfo").textContent =
            `Page ${pageData.number + 1} of ${Math.max(1, pageData.totalPages)} (${pageData.totalElements} total)`;
        document.getElementById("prevPageBtn").disabled = pageData.first;
        document.getElementById("nextPageBtn").disabled = pageData.last;
    } catch (err) {
        alertBox.textContent = err.message;
        alertBox.classList.remove("d-none");
    }
}

async function initDetailPage() {
    const params = new URLSearchParams(window.location.search);
    const id = params.get("id");
    if (!id) {
        showDetailAlert("danger", "No incident ID specified.");
        return;
    }

    await loadIncidentDetail(id);

    document.getElementById("btnVerify").addEventListener("click", () => submitVerification(id, "verify", "Confirm verifying this incident as a real emergency?"));
    document.getElementById("btnReview").addEventListener("click", () => submitVerification(id, "request-review", "Flag this incident for further review?"));
    document.getElementById("btnFalseAlarm").addEventListener("click", () => submitVerification(id, "mark-false-alarm", "Mark this incident as a FALSE ALARM?"));
    document.getElementById("btnUpdateSeverity").addEventListener("click", () => updateSeverity(id));
    document.getElementById("btnResolveIncident").addEventListener("click", () => resolveIncident(id));
    document.getElementById("btnInitiateCall")?.addEventListener("click", () => triggerIncidentCall(id, false));
    document.getElementById("btnRetryCall")?.addEventListener("click", () => triggerIncidentCall(id, true));
    document.getElementById("btnFindNearby")?.addEventListener("click", () => findNearbyServices());
}

let currentIncident = null;

async function loadIncidentDetail(id) {
    try {
        const [incRes, detRes, evRes, histRes, callRes, contactsRes] = await Promise.all([
            api.get(`/incidents/${encodeURIComponent(id)}`),
            api.get(`/ai/detections/incident/${encodeURIComponent(id)}?size=20`),
            api.get(`/incidents/${encodeURIComponent(id)}/evidence`),
            api.get(`/incidents/${encodeURIComponent(id)}/history`),
            api.get(`/calls/incident/${encodeURIComponent(id)}`).catch(() => ({ data: [] })),
            api.get(`/emergency-contacts`).catch(() => ({ data: [] }))
        ]);

        const inc = incRes.data;
        currentIncident = inc;
        renderCallPanel(inc, callRes.data || [], contactsRes.data || []);
        document.getElementById("detCode").textContent = inc.incidentCode;
        document.getElementById("detDetectedAt").textContent = `Detected: ${formatUtcDate(inc.detectedAt)}`;
        document.getElementById("detDescription").textContent = inc.description || "No description provided.";
        document.getElementById("detType").textContent = inc.incidentType;
        document.getElementById("detCamera").textContent = `${inc.cameraCode} (ID #${inc.cameraId})`;
        document.getElementById("detCoords").textContent = `${inc.latitude}, ${inc.longitude}`;
        document.getElementById("detVerifiedAt").textContent = formatUtcDate(inc.verifiedAt);

        const sevBadge = document.getElementById("detSeverityBadge");
        sevBadge.className = statusBadgeClass(inc.severity);
        sevBadge.textContent = inc.severity;

        const stBadge = document.getElementById("detStatusBadge");
        stBadge.className = statusBadgeClass(inc.status);
        stBadge.textContent = inc.status;

        const aiList = document.getElementById("detAiList");
        aiList.textContent = "";
        const dets = (detRes.data && detRes.data.content) ? detRes.data.content : [];
        if (!dets.length) {
            aiList.textContent = "No AI detection records linked.";
        } else {
            dets.forEach(d => {
                const item = createEl("div", "border rounded p-2 mb-2");
                item.appendChild(createEl("div", "fw-semibold", `${d.detectionType} (${d.modelName})`));
                item.appendChild(createEl("div", "text-ds-secondary", `Model Score: ${d.confidenceScore} • ${formatUtcDate(d.detectedAt)}`));
                aiList.appendChild(item);
            });
        }

        const evList = document.getElementById("detEvidenceList");
        evList.textContent = "";
        const evs = evRes.data || [];
        if (!evs.length) {
            evList.textContent = "No evidence metadata recorded.";
        } else {
            evs.forEach(ev => {
                const item = createEl("div", "border rounded p-2 mb-2");
                item.appendChild(createEl("div", "fw-semibold", ev.fileName));
                item.appendChild(createEl("div", "text-ds-secondary", `${ev.fileType} (${ev.fileSize} bytes) • ${ev.filePath}`));
                evList.appendChild(item);
            });
        }

        const timelineList = document.getElementById("detTimelineList");
        timelineList.textContent = "";
        const hist = histRes.data || [];
        if (!hist.length) {
            timelineList.textContent = "No activity history recorded yet.";
        } else {
            hist.forEach(h => {
                const item = createEl("div", "border-start border-2 border-success ps-3 pb-2 mb-2");
                item.appendChild(createEl("div", "fw-semibold", `${h.previousStatus || "INIT"} -> ${h.newStatus}`));
                item.appendChild(createEl("div", "text-ds-secondary", `${h.remarks || ""} (${formatUtcDate(h.updatedAt)})`));
                timelineList.appendChild(item);
            });
        }
    } catch (err) {
        showDetailAlert("danger", err.message);
    }
}

async function submitVerification(id, action, confirmText) {
    if (!window.confirm(confirmText)) return;
    const remarks = document.getElementById("verifyRemarks").value.trim();
    const finalSeverity = document.getElementById("verifyFinalSeverity").value || null;

    try {
        await api.post(`/incidents/${encodeURIComponent(id)}/${action}`, {
            verifiedByUserId: currentUser.id,
            remarks,
            finalSeverity
        });
        showDetailAlert("success", "Verification decision saved.");
        await loadIncidentDetail(id);
    } catch (err) {
        showDetailAlert("danger", err.message);
    }
}

async function updateSeverity(id) {
    const severity = document.getElementById("sevSelect").value;
    const reason = document.getElementById("sevReason").value.trim();
    if (!reason) {
        showDetailAlert("danger", "Please enter a reason for changing severity.");
        return;
    }
    try {
        await api.put(`/incidents/${encodeURIComponent(id)}/severity`, {
            severity,
            reason,
            updatedByUserId: currentUser.id
        });
        document.getElementById("sevReason").value = "";
        showDetailAlert("success", "Incident severity updated.");
        await loadIncidentDetail(id);
    } catch (err) {
        showDetailAlert("danger", err.message);
    }
}

async function resolveIncident(id) {
    if (!window.confirm("Mark this incident as RESOLVED?")) return;
    try {
        await api.patch(`/incidents/${encodeURIComponent(id)}/status`, {
            incidentStatus: "RESOLVED",
            updatedByUserId: currentUser.id,
            remarks: "Incident resolved by operator."
        });
        showDetailAlert("success", "Incident marked as RESOLVED.");
        await loadIncidentDetail(id);
    } catch (err) {
        showDetailAlert("danger", err.message);
    }
}

function showDetailAlert(type, message) {
    const box = document.getElementById("detailAlert");
    box.className = `alert alert-${type}`;
    box.textContent = message;
    box.classList.remove("d-none");
}

function resolveRouteCategory(incidentType) {
    if (incidentType === "SUSPECTED_PHYSICAL_ALTERCATION") return "POLICE";
    if (incidentType === "FIRE" || incidentType === "SMOKE") return "FIRE_SERVICE";
    return "AMBULANCE";
}

function renderCallPanel(inc, calls, contacts) {
    const infoBox = document.getElementById("callRoutingInfo");
    const btnCall = document.getElementById("btnInitiateCall");
    const btnRetry = document.getElementById("btnRetryCall");
    const logsBox = document.getElementById("incidentCallLogs");
    if (!infoBox || !btnCall || !btnRetry || !logsBox) return;

    const category = resolveRouteCategory(inc.incidentType);
    const contact = contacts.find(c => c.contactCategory === category);
    infoBox.textContent = contact
        ? `Routed Category: ${category} • ${contact.contactName} (${contact.phoneNumber})`
        : `Routed Category: ${category}`;

    const verifiedStatuses = ["VERIFIED", "DISPATCH_REQUESTED", "TEAM_ASSIGNED", "RESPONSE_IN_PROGRESS"];
    const canCall = verifiedStatuses.includes(inc.status);
    btnCall.disabled = !canCall || calls.length > 0;
    btnRetry.disabled = !canCall || calls.length === 0;

    logsBox.textContent = "";
    if (!calls.length) {
        logsBox.textContent = "No outgoing calls recorded.";
    } else {
        calls.forEach(c => {
            const item = createEl("div", "border rounded p-2 mb-2");
            item.appendChild(createEl("div", "fw-semibold", `${c.contactCategory} • ${c.contactNumber || "-"} (${c.callStatus})`));
            item.appendChild(createEl("div", "text-ds-secondary", `Attempt #${c.attemptNumber} • ${c.callMode || "TEST_MODE"} • ${formatUtcDate(c.attemptedAt)}`));
            logsBox.appendChild(item);
        });
    }
}

async function triggerIncidentCall(id, retry) {
    const msg = retry ? "Retry outgoing emergency call for this verified incident?" : "Initiate outgoing emergency call for this verified incident?";
    if (!window.confirm(msg)) return;
    try {
        const res = await api.post(`/calls/incident/${encodeURIComponent(id)}?retry=${retry ? "true" : "false"}`, {});
        const data = res.data || {};
        const shareBox = document.getElementById("callLocationShareBox");
        if (shareBox && data.locationShareUrl) {
            shareBox.textContent = "";
            shareBox.className = "alert alert-success py-2 small mb-3";
            shareBox.appendChild(createEl("div", "fw-semibold", `Google Maps Location (${data.locationShareStatus}) sent to ${data.locationSharedTo || "contact"}:`));
            const link = createEl("a", "text-break", data.locationShareUrl);
            link.href = data.locationShareUrl;
            link.target = "_blank";
            link.rel = "noopener noreferrer";
            shareBox.appendChild(link);
        }
        showDetailAlert("success", `Call ${data.callStatus}: ${data.callMode || "TEST_MODE"} (${data.providerReferenceId || "Logged"})`);
        await loadIncidentDetail(id);
    } catch (err) {
        showDetailAlert("danger", err.message);
    }
}

async function findNearbyServices() {
    const listBox = document.getElementById("nearbyServicesList");
    if (!listBox || !currentIncident) return;
    if (currentIncident.latitude === null || currentIncident.longitude === null) {
        listBox.textContent = "Incident coordinates are not available.";
        return;
    }

    const category = resolveRouteCategory(currentIncident.incidentType);
    listBox.textContent = "Querying Google Maps nearby services...";
    try {
        const res = await api.get(
            `/locations/nearby?latitude=${encodeURIComponent(currentIncident.latitude)}&longitude=${encodeURIComponent(currentIncident.longitude)}&category=${encodeURIComponent(category)}`
        );
        const payload = res.data || {};
        listBox.textContent = "";
        if (!payload.configured) {
            listBox.appendChild(createEl("div", "text-warning fw-semibold", payload.message || "Google Maps API key not configured."));
            if (payload.incidentLocationUrl) {
                const mapLink = createEl("a", "d-inline-block mt-1", "Open Incident Location in Google Maps");
                mapLink.href = payload.incidentLocationUrl;
                mapLink.target = "_blank";
                mapLink.rel = "noopener noreferrer";
                listBox.appendChild(mapLink);
            }
            return;
        }

        const places = payload.results || [];
        if (!places.length) {
            listBox.textContent = payload.message || "No nearby facilities returned.";
            return;
        }

        places.forEach(p => {
            const item = createEl("div", "border rounded p-2 mb-2");
            item.appendChild(createEl("div", "fw-semibold text-dark", p.name || "Facility"));
            if (p.vicinity) item.appendChild(createEl("div", "text-ds-secondary", p.vicinity));
            if (p.latitude !== undefined && p.longitude !== undefined) {
                item.appendChild(createEl("div", "text-ds-secondary", `Coords: ${p.latitude}, ${p.longitude}`));
            }
            if (p.googleMapsUrl) {
                const a = createEl("a", "small fw-semibold", "Open in Google Maps");
                a.href = p.googleMapsUrl;
                a.target = "_blank";
                a.rel = "noopener noreferrer";
                item.appendChild(a);
            }
            listBox.appendChild(item);
        });
    } catch (err) {
        listBox.textContent = `Error: ${err.message}`;
    }
}

init();

/* ============================================================================
   DRISHTI SURAKSHA — Emergency Map (Google Maps JS API + Leaflet Fallback)
   Uses ONLY existing /api/v1/map/* REST endpoints + STOMP WebSocket updates.
   ============================================================================ */

import { api, getStoredToken } from "./api.js";
import { APP_CONFIG, createEl, formatUtcDate, getGoogleMapsBrowserKey } from "./config.js";
import { requireAuth } from "./auth.js";
import { initNavigation } from "./navigation.js";

let usingGoogleMaps = false;
let gMap = null;
let gInfoWindow = null;
let gDirectionsService = null;
let gDirectionsRenderer = null;
let gMarkers = { cameras: [], incidents: [], teams: [] };

let leafletMap = null;
let cameraLayer = null;
let incidentLayer = null;
let teamLayer = null;

let cachedCameras = [];
let cachedIncidents = [];
let cachedTeams = [];
let searchFilter = "";

const DEFAULT_CENTER = { lat: 28.6139, lng: 77.2090 };
const DEFAULT_ZOOM = 13;

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;

    initNavigation(user, "Emergency Map", (q) => {
        searchFilter = q.trim().toLowerCase();
        renderIncidentMarkers();
    });

    const providerBadge = document.getElementById("mapProviderBadge");
    const gmapsKey = getGoogleMapsBrowserKey();

    if (gmapsKey) {
        try {
            await loadGoogleMapsScript(gmapsKey);
            initGoogleMap();
            usingGoogleMaps = true;
            if (providerBadge) {
                providerBadge.className = "ds-badge ds-badge-emerald";
                providerBadge.textContent = "Google Maps";
            }
        } catch (err) {
            initLeafletMap();
            showMapAlert("warning", `Google Maps failed to load (${err.message}). Using OpenStreetMap fallback.`);
        }
    } else {
        initLeafletMap();
        if (providerBadge) {
            providerBadge.className = "ds-badge ds-badge-neutral";
            providerBadge.textContent = "OpenStreetMap (No GMaps Key)";
        }
    }

    document.getElementById("layerCameras").addEventListener("change", () => renderCameraMarkers(cachedCameras));
    document.getElementById("layerIncidents").addEventListener("change", renderIncidentMarkers);
    document.getElementById("layerTeams").addEventListener("change", () => renderTeamMarkers(cachedTeams));
    document.getElementById("layerFalseAlarms").addEventListener("change", loadMapData);
    document.getElementById("mapSeverityFilter").addEventListener("change", renderIncidentMarkers);
    document.getElementById("mapStatusFilter")?.addEventListener("change", renderIncidentMarkers);
    document.getElementById("resetMapViewBtn").addEventListener("click", resetMapView);
    document.getElementById("simulateMoveBtn").addEventListener("click", simulateTeamMove);

    await loadMapData();
    connectWebSocket();
}

function loadGoogleMapsScript(apiKey) {
    if (window.google && window.google.maps) return Promise.resolve();
    return new Promise((resolve, reject) => {
        const script = document.createElement("script");
        script.src = `https://maps.googleapis.com/maps/api/js?key=${encodeURIComponent(apiKey)}`;
        script.async = true;
        script.defer = true;
        script.onload = () => resolve();
        script.onerror = () => reject(new Error("Invalid or blocked Google Maps API key"));
        document.head.appendChild(script);
    });
}

function initGoogleMap() {
    const container = document.getElementById("emergencyMap");
    gMap = new google.maps.Map(container, {
        center: DEFAULT_CENTER,
        zoom: DEFAULT_ZOOM,
        mapTypeControl: true,
        streetViewControl: false
    });
    gInfoWindow = new google.maps.InfoWindow();
    gDirectionsService = new google.maps.DirectionsService();
    gDirectionsRenderer = new google.maps.DirectionsRenderer({ map: gMap, suppressMarkers: false });
}

function initLeafletMap() {
    usingGoogleMaps = false;
    leafletMap = L.map("emergencyMap").setView([DEFAULT_CENTER.lat, DEFAULT_CENTER.lng], DEFAULT_ZOOM);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution: "&copy; OpenStreetMap contributors"
    }).addTo(leafletMap);
    cameraLayer = L.layerGroup().addTo(leafletMap);
    incidentLayer = L.layerGroup().addTo(leafletMap);
    teamLayer = L.layerGroup().addTo(leafletMap);
}

function resetMapView() {
    if (usingGoogleMaps && gMap) {
        gMap.setCenter(DEFAULT_CENTER);
        gMap.setZoom(DEFAULT_ZOOM);
    } else if (leafletMap) {
        leafletMap.setView([DEFAULT_CENTER.lat, DEFAULT_CENTER.lng], DEFAULT_ZOOM);
    }
}

function showMapAlert(type, msg) {
    const alertBox = document.getElementById("mapAlert");
    alertBox.className = `alert alert-${type}`;
    alertBox.textContent = msg;
    alertBox.classList.remove("d-none");
}

async function loadMapData() {
    const includeFalse = document.getElementById("layerFalseAlarms").checked;
    try {
        const [camRes, incRes, teamRes] = await Promise.all([
            api.get("/map/cameras"),
            api.get(`/map/incidents?includeFalseAlarms=${includeFalse}`),
            api.get("/map/response-teams")
        ]);

        cachedCameras = camRes.data || [];
        cachedIncidents = incRes.data || [];
        cachedTeams = teamRes.data || [];

        renderCameraMarkers(cachedCameras);
        renderIncidentMarkers();
        renderTeamMarkers(cachedTeams);
    } catch (err) {
        showMapAlert("danger", err.message);
    }
}

function severityColor(severity) {
    switch (severity) {
        case "LOW": return "#23875A";
        case "MEDIUM": return "#E5A13B";
        case "HIGH": return "#D97706";
        case "CRITICAL": return "#C73C3C";
        default: return "#718078";
    }
}

function clearGoogleMarkers(group) {
    gMarkers[group].forEach(m => m.setMap(null));
    gMarkers[group] = [];
}

function renderCameraMarkers(cameras) {
    const visible = document.getElementById("layerCameras").checked;
    if (usingGoogleMaps) {
        clearGoogleMarkers("cameras");
        if (!visible) return;
        cameras.filter(c => c.latitude != null && c.longitude != null).forEach(cam => {
            const marker = new google.maps.Marker({
                position: { lat: Number(cam.latitude), lng: Number(cam.longitude) },
                map: gMap,
                title: `${cam.cameraName} (${cam.cameraCode})`,
                icon: {
                    path: google.maps.SymbolPath.CIRCLE,
                    scale: 7,
                    fillColor: "#23875A",
                    fillOpacity: 0.9,
                    strokeColor: "#172D25",
                    strokeWeight: 2
                }
            });
            marker.addListener("click", () => {
                const wrap = buildCameraPopupNode(cam);
                gInfoWindow.setContent(wrap);
                gInfoWindow.open(gMap, marker);
            });
            gMarkers.cameras.push(marker);
        });
        return;
    }

    cameraLayer.clearLayers();
    if (!visible) return;
    cameras.filter(c => c.latitude != null && c.longitude != null).forEach(cam => {
        const marker = L.circleMarker([Number(cam.latitude), Number(cam.longitude)], {
            radius: 7, color: "#172D25", fillColor: "#23875A", fillOpacity: 0.9
        });
        marker.bindPopup(buildCameraPopupNode(cam));
        cameraLayer.addLayer(marker);
    });
}

function buildCameraPopupNode(cam) {
    const popup = createEl("div", "small");
    popup.appendChild(createEl("div", "fw-bold", `${cam.cameraName} (${cam.cameraCode})`));
    popup.appendChild(createEl("div", "", `Location: ${cam.locationName}`));
    popup.appendChild(createEl("div", "", `Status: ${cam.cameraStatus}`));
    const link = createEl("a", "d-block mt-1 fw-semibold", "Open Live Monitoring");
    link.href = "live-monitoring.html";
    popup.appendChild(link);
    return popup;
}

function renderIncidentMarkers() {
    const visible = document.getElementById("layerIncidents").checked;
    const sevFilter = document.getElementById("mapSeverityFilter").value;
    const statusFilter = document.getElementById("mapStatusFilter")?.value || "";

    const filtered = cachedIncidents
        .filter(inc => !sevFilter || inc.severity === sevFilter)
        .filter(inc => !statusFilter || inc.status === statusFilter)
        .filter(inc => !searchFilter
            || inc.incidentCode.toLowerCase().includes(searchFilter)
            || inc.incidentType.toLowerCase().includes(searchFilter));

    const missingCoords = filtered.filter(inc => inc.latitude == null || inc.longitude == null);
    const missingBox = document.getElementById("missingCoordsBox");
    if (missingBox) {
        if (missingCoords.length) {
            missingBox.textContent = `${missingCoords.length} incident(s) have unavailable coordinates and are not plotted.`;
            missingBox.classList.remove("d-none");
        } else {
            missingBox.classList.add("d-none");
        }
    }

    const plottable = visible ? filtered.filter(inc => inc.latitude != null && inc.longitude != null) : [];

    if (usingGoogleMaps) {
        clearGoogleMarkers("incidents");
        plottable.forEach(inc => {
            const color = severityColor(inc.severity);
            const marker = new google.maps.Marker({
                position: { lat: Number(inc.latitude), lng: Number(inc.longitude) },
                map: gMap,
                title: `${inc.incidentCode} (${inc.severity})`,
                icon: {
                    path: google.maps.SymbolPath.CIRCLE,
                    scale: 9,
                    fillColor: color,
                    fillOpacity: 0.9,
                    strokeColor: "#172D25",
                    strokeWeight: 1.5
                }
            });
            marker.addListener("click", () => {
                gInfoWindow.setContent(buildIncidentPopupNode(inc));
                gInfoWindow.open(gMap, marker);
            });
            gMarkers.incidents.push(marker);
        });
        return;
    }

    incidentLayer.clearLayers();
    plottable.forEach(inc => {
        const color = severityColor(inc.severity);
        const marker = L.circleMarker([Number(inc.latitude), Number(inc.longitude)], {
            radius: 9, color, fillColor: color, fillOpacity: 0.85
        });
        marker.bindPopup(buildIncidentPopupNode(inc));
        incidentLayer.addLayer(marker);
    });
}

function buildIncidentPopupNode(inc) {
    const popup = createEl("div", "small");
    popup.appendChild(createEl("div", "fw-bold", `${inc.incidentCode} — ${inc.incidentType}`));
    popup.appendChild(createEl("div", "", `Severity: ${inc.severity} | Status: ${inc.status}`));
    popup.appendChild(createEl("div", "", `Camera: ${inc.cameraCode || "UNASSIGNED"} | Detected: ${formatUtcDate(inc.detectedAt)}`));

    const actions = createEl("div", "d-flex flex-wrap gap-2 mt-2");
    const viewLink = createEl("a", "fw-semibold", "View Incident");
    viewLink.href = `incident-details.html?id=${encodeURIComponent(inc.id)}`;
    actions.appendChild(viewLink);

    const gmapsLink = createEl("a", "fw-semibold", "Open in Google Maps");
    gmapsLink.href = `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(inc.latitude)},${encodeURIComponent(inc.longitude)}`;
    gmapsLink.target = "_blank";
    gmapsLink.rel = "noopener noreferrer";
    actions.appendChild(gmapsLink);

    if (usingGoogleMaps && gDirectionsService) {
        const routeBtn = createEl("button", "btn btn-sm btn-ds-outline py-0 px-2", "Route Team");
        routeBtn.type = "button";
        routeBtn.addEventListener("click", () => calculateGoogleRoute(inc));
        actions.appendChild(routeBtn);
    }

    popup.appendChild(actions);
    return popup;
}

function calculateGoogleRoute(inc) {
    const team = cachedTeams.find(t => t.currentLatitude != null && t.currentLongitude != null);
    const routeBox = document.getElementById("routeSummaryBox");
    if (!team) {
        if (routeBox) {
            routeBox.textContent = "No response team with valid GPS coordinates is available for routing.";
            routeBox.classList.remove("d-none");
        }
        return;
    }
    gDirectionsService.route({
        origin: { lat: Number(team.currentLatitude), lng: Number(team.currentLongitude) },
        destination: { lat: Number(inc.latitude), lng: Number(inc.longitude) },
        travelMode: google.maps.TravelMode.DRIVING
    }, (res, status) => {
        if (status === "OK" && res.routes && res.routes[0] && res.routes[0].legs[0]) {
            gDirectionsRenderer.setDirections(res);
            const leg = res.routes[0].legs[0];
            if (routeBox) {
                routeBox.textContent = `Route from ${team.teamName} to ${inc.incidentCode}: ${leg.distance.text} • ETA ${leg.duration.text}`;
                routeBox.classList.remove("d-none");
            }
        } else if (routeBox) {
            routeBox.textContent = `Google Directions unavailable (${status}).`;
            routeBox.classList.remove("d-none");
        }
    });
}

function renderTeamMarkers(teams) {
    const visible = document.getElementById("layerTeams").checked;
    const plottable = visible ? teams.filter(t => t.currentLatitude != null && t.currentLongitude != null) : [];

    if (usingGoogleMaps) {
        clearGoogleMarkers("teams");
        plottable.forEach(team => {
            const marker = new google.maps.Marker({
                position: { lat: Number(team.currentLatitude), lng: Number(team.currentLongitude) },
                map: gMap,
                title: team.teamName,
                icon: {
                    path: google.maps.SymbolPath.CIRCLE,
                    scale: 7,
                    fillColor: "#2E86C1",
                    fillOpacity: 0.9,
                    strokeColor: "#1B4F72",
                    strokeWeight: 2
                }
            });
            marker.addListener("click", () => {
                const popup = createEl("div", "small");
                popup.appendChild(createEl("div", "fw-bold", team.teamName));
                popup.appendChild(createEl("div", "", `Type: ${team.teamType} | ${team.availabilityStatus}`));
                popup.appendChild(createEl("div", "text-ds-secondary", `Source: ${team.locationSource || "Configured"}`));
                gInfoWindow.setContent(popup);
                gInfoWindow.open(gMap, marker);
            });
            gMarkers.teams.push(marker);
        });
        return;
    }

    teamLayer.clearLayers();
    plottable.forEach(team => {
        const marker = L.circleMarker([Number(team.currentLatitude), Number(team.currentLongitude)], {
            radius: 7, color: "#1B4F72", fillColor: "#2E86C1", fillOpacity: 0.85
        });
        const popup = createEl("div", "small");
        popup.appendChild(createEl("div", "fw-bold", team.teamName));
        popup.appendChild(createEl("div", "", `Type: ${team.teamType} | ${team.availabilityStatus}`));
        popup.appendChild(createEl("div", "text-ds-secondary", `Source: ${team.locationSource || "Configured"}`));
        marker.bindPopup(popup);
        teamLayer.addLayer(marker);
    });
}

async function simulateTeamMove() {
    const team = cachedTeams.find(t => t.currentLatitude && t.currentLongitude) || cachedTeams[0];
    if (!team) return;
    try {
        await api.post("/locations/simulate", { teamId: team.id });
        await loadMapData();
    } catch (err) {
        showMapAlert("danger", err.message);
    }
}

function connectWebSocket() {
    const badge = document.getElementById("wsStatusBadge");
    const token = getStoredToken();
    if (!token || typeof StompJs === "undefined") {
        badge.className = "ds-badge ds-badge-amber";
        badge.textContent = "REST Mode (No WS)";
        return;
    }

    const client = new StompJs.Client({
        brokerURL: APP_CONFIG.WS_URL,
        connectHeaders: { Authorization: `Bearer ${token}` },
        reconnectDelay: 5000,
        onConnect: () => {
            badge.className = "ds-badge ds-badge-emerald";
            badge.textContent = "Live WS Connected";
            client.subscribe("/topic/map-updates", () => {
                loadMapData();
            });
        },
        onWebSocketClose: () => {
            badge.className = "ds-badge ds-badge-amber";
            badge.textContent = "Reconnecting...";
        },
        onStompError: () => {
            badge.className = "ds-badge ds-badge-critical";
            badge.textContent = "WS Auth Error";
        }
    });
    client.activate();
}

init();

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, getGoogleMapsBrowserKey, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let user = null;
let pickerGMap = null;
let pickerGMarker = null;
let pickerGeocoder = null;
let pickerLeafletMap = null;
let pickerLeafletMarker = null;

async function init() {
    user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;
    initNavigation(user, "Response Teams");

    if (user.role === "ADMIN") {
        document.getElementById("teamFormCol").classList.remove("d-none");
        document.getElementById("teamTableCol").className = "col-lg-8";
        document.getElementById("registerTeamForm").addEventListener("submit", handleRegister);
        await initLocationPicker();
    }

    await loadTeams();
}

function setPickedCoords(lat, lng) {
    const latInput = document.getElementById("teamLat");
    const lngInput = document.getElementById("teamLng");
    if (latInput) latInput.value = Number(lat).toFixed(7);
    if (lngInput) lngInput.value = Number(lng).toFixed(7);

    if (pickerGMap) {
        const pos = { lat: Number(lat), lng: Number(lng) };
        if (!pickerGMarker) {
            pickerGMarker = new google.maps.Marker({ position: pos, map: pickerGMap });
        } else {
            pickerGMarker.setPosition(pos);
        }
        pickerGMap.panTo(pos);
    } else if (pickerLeafletMap) {
        const pos = [Number(lat), Number(lng)];
        if (!pickerLeafletMarker) {
            pickerLeafletMarker = L.marker(pos).addTo(pickerLeafletMap);
        } else {
            pickerLeafletMarker.setLatLng(pos);
        }
        pickerLeafletMap.panTo(pos);
    }
}

async function initLocationPicker() {
    const container = document.getElementById("teamLocationPickerMap");
    if (!container) return;

    const defaultCenter = { lat: 28.6139, lng: 77.2090 };
    const key = getGoogleMapsBrowserKey();

    if (key) {
        try {
            if (!(window.google && window.google.maps)) {
                await new Promise((resolve, reject) => {
                    const s = document.createElement("script");
                    s.src = `https://maps.googleapis.com/maps/api/js?key=${encodeURIComponent(key)}`;
                    s.async = true;
                    s.defer = true;
                    s.onload = () => resolve();
                    s.onerror = () => reject(new Error("Google Maps failed"));
                    document.head.appendChild(s);
                });
            }
            pickerGMap = new google.maps.Map(container, { center: defaultCenter, zoom: 12, streetViewControl: false });
            pickerGeocoder = new google.maps.Geocoder();
            pickerGMap.addListener("click", (e) => setPickedCoords(e.latLng.lat(), e.latLng.lng()));
        } catch {
            initLeafletPicker(container, defaultCenter);
        }
    } else {
        initLeafletPicker(container, defaultCenter);
    }

    document.getElementById("btnUseMyTeamLocation")?.addEventListener("click", () => {
        if (!navigator.geolocation) {
            showAlert("warning", "Geolocation is not supported by this browser.");
            return;
        }
        navigator.geolocation.getCurrentPosition(
            (pos) => setPickedCoords(pos.coords.latitude, pos.coords.longitude),
            () => showAlert("warning", "Unable to access GPS location. Please allow location permission or click the map.")
        );
    });

    document.getElementById("btnSearchTeamLocation")?.addEventListener("click", () => {
        const query = document.getElementById("teamAddressSearch")?.value.trim();
        if (!query) return;
        if (pickerGeocoder) {
            pickerGeocoder.geocode({ address: query }, (results, status) => {
                if (status === "OK" && results && results[0]) {
                    const loc = results[0].geometry.location;
                    setPickedCoords(loc.lat(), loc.lng());
                } else {
                    showAlert("warning", `Location search returned: ${status}`);
                }
            });
        } else {
            showAlert("info", "Click directly on the map to pick coordinates (Geocoding requires Google Maps API key).");
        }
    });
}

function initLeafletPicker(container, center) {
    if (typeof L === "undefined") return;
    pickerLeafletMap = L.map(container).setView([center.lat, center.lng], 12);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution: "&copy; OpenStreetMap"
    }).addTo(pickerLeafletMap);
    pickerLeafletMap.on("click", (e) => setPickedCoords(e.latlng.lat, e.latlng.lng));
}

async function loadTeams() {
    const tbody = document.getElementById("teamsTableBody");
    try {
        const res = await api.get("/response-teams?size=50");
        const items = (res.data && res.data.content) ? res.data.content : [];
        tbody.textContent = "";

        if (!items.length) {
            const tr = createEl("tr");
            const td = createEl("td", "text-center py-4 text-ds-secondary", "No response teams registered.");
            td.colSpan = 7;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        items.forEach(t => {
            const tr = createEl("tr");
            tr.appendChild(createEl("td", "", `#${t.id}`));
            tr.appendChild(createEl("td", "fw-semibold", t.teamName));
            tr.appendChild(createEl("td", "", t.teamType));
            tr.appendChild(createEl("td", "", t.contactNumber));

            const avTd = createEl("td");
            avTd.appendChild(createEl("span", statusBadgeClass(t.availabilityStatus), t.availabilityStatus));
            tr.appendChild(avTd);

            tr.appendChild(createEl("td", "small text-ds-secondary",
                t.currentLatitude && t.currentLongitude ? `${t.currentLatitude}, ${t.currentLongitude}` : "—"));

            const actTd = createEl("td", "d-flex gap-1");
            if (user.role === "ADMIN") {
                ["AVAILABLE", "BUSY", "OFFLINE"].forEach(st => {
                    if (t.availabilityStatus !== st) {
                        const btn = createEl("button", "btn btn-sm btn-ds-outline", st);
                        btn.addEventListener("click", () => updateAvailability(t.id, st));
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
        await api.post("/response-teams", {
            teamName: document.getElementById("teamName").value.trim(),
            teamType: document.getElementById("teamType").value,
            contactNumber: document.getElementById("teamContact").value.trim(),
            currentLatitude: document.getElementById("teamLat").value ? Number(document.getElementById("teamLat").value) : null,
            currentLongitude: document.getElementById("teamLng").value ? Number(document.getElementById("teamLng").value) : null
        });
        e.target.reset();
        showAlert("success", "Simulated response team registered.");
        await loadTeams();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function updateAvailability(id, availabilityStatus) {
    try {
        await api.patch(`/response-teams/${id}/availability`, { availabilityStatus });
        showAlert("success", "Team availability updated.");
        await loadTeams();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function showAlert(type, msg) {
    const box = document.getElementById("teamsAlert");
    box.className = `alert alert-${type}`;
    box.textContent = msg;
    box.classList.remove("d-none");
}

init();

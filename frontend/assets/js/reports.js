import { getStoredToken } from "./api.js";
import { requireAuth } from "./auth.js";
import { APP_CONFIG } from "./config.js";
import { initNavigation } from "./navigation.js";

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;
    initNavigation(user, "Reports & Exports");

    document.getElementById("exportCsvBtn").addEventListener("click", () => downloadReport("csv"));
    document.getElementById("exportPdfBtn").addEventListener("click", () => downloadReport("pdf"));
}

async function downloadReport(format) {
    const alertBox = document.getElementById("reportsAlert");
    alertBox.classList.add("d-none");

    const params = new URLSearchParams();
    params.set("reportType", document.getElementById("repType").value);
    params.set("format", format);
    const s = document.getElementById("repStart").value;
    const e = document.getElementById("repEnd").value;
    if (s) params.set("startDate", s);
    if (e) params.set("endDate", e);

    try {
        const resp = await fetch(`${APP_CONFIG.API_BASE_URL}/reports/export?${params.toString()}`, {
            headers: { Authorization: `Bearer ${getStoredToken()}` }
        });
        if (!resp.ok) {
            throw new Error(`Export failed (HTTP ${resp.status})`);
        }
        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = `drishti-${document.getElementById("repType").value}-report.${format}`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        URL.revokeObjectURL(url);
    } catch (err) {
        alertBox.className = "alert alert-danger";
        alertBox.textContent = err.message;
        alertBox.classList.remove("d-none");
    }
}

init();

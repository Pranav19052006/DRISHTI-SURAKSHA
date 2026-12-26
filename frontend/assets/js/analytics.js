import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl } from "./config.js";
import { initNavigation } from "./navigation.js";
import { loadSystemHealthCard } from "./system-health.js";

let trendChart = null;
let sevChart = null;
let typeChart = null;
let confChart = null;

async function init() {
    const user = await requireAuth(["ADMIN", "OPERATOR"]);
    if (!user) return;
    initNavigation(user, "Analytics & Intelligence");

    document.getElementById("anApplyBtn").addEventListener("click", loadAllAnalytics);
    document.getElementById("evalForm").addEventListener("submit", runEvaluation);

    await loadAllAnalytics();
    if (user.role === "ADMIN") {
        await loadSystemHealthCard();
    }
}

function buildQuery() {
    const params = new URLSearchParams();
    const s = document.getElementById("anStartDate").value;
    const e = document.getElementById("anEndDate").value;
    const c = document.getElementById("anCategory").value;
    const sev = document.getElementById("anSeverity").value;
    if (s) params.set("startDate", s);
    if (e) params.set("endDate", e);
    if (c) params.set("category", c);
    if (sev) params.set("severity", sev);
    const str = params.toString();
    return str ? `?${str}` : "";
}

async function loadAllAnalytics() {
    const q = buildQuery();
    const alertBox = document.getElementById("analyticsAlert");
    alertBox.classList.add("d-none");

    try {
        const [ovRes, trRes, catRes, sevRes, faRes, verRes, dispRes, confRes, insRes] = await Promise.all([
            api.get(`/analytics/overview${q}`),
            api.get(`/analytics/incidents/trends${q}`),
            api.get(`/analytics/incidents/categories${q}`),
            api.get(`/analytics/incidents/severity${q}`),
            api.get(`/analytics/false-alarms${q}`),
            api.get(`/analytics/verification${q}`),
            api.get(`/analytics/dispatch${q}`),
            api.get(`/analytics/ai-detections/confidence${q}`),
            api.get("/analytics/insights")
        ]);

        document.getElementById("anTotal").textContent = ovRes.data.totalIncidents;
        document.getElementById("anFalseRate").textContent = `${faRes.data.falseAlarmRatePercent}%`;
        document.getElementById("anAvgVerify").textContent =
            verRes.data.averageVerificationSeconds !== null ? `${verRes.data.averageVerificationSeconds}s` : "Unavailable";
        document.getElementById("anAvgResolve").textContent =
            dispRes.data.averageResolutionSeconds !== null ? `${dispRes.data.averageResolutionSeconds}s` : "Unavailable";

        trendChart = renderChart(trendChart, "anTrendChart", "line", trRes.data || {}, "#23875A");
        sevChart = renderChart(sevChart, "anSeverityChart", "doughnut", sevRes.data || {}, ["#23875A", "#E5A13B", "#C73C3C", "#356B50"]);
        typeChart = renderChart(typeChart, "anTypeChart", "bar", catRes.data || {}, "#172D25");
        confChart = renderChart(confChart, "anConfChart", "bar", confRes.data || {}, "#356B50");

        const insBox = document.getElementById("insightsList");
        insBox.textContent = "";
        const insights = (insRes.data && insRes.data.insights) ? insRes.data.insights : [];
        if (!insights.length) {
            insBox.textContent = "No operational insights available.";
        } else {
            insights.forEach(item => {
                const div = createEl("div", "border-start border-2 border-success ps-2 mb-2");
                div.appendChild(createEl("div", "fw-semibold", item.category));
                div.appendChild(createEl("div", "", item.message));
                insBox.appendChild(div);
            });
        }
    } catch (err) {
        alertBox.textContent = err.message;
        alertBox.classList.remove("d-none");
    }
}

function renderChart(existing, canvasId, type, dataMap, color) {
    if (existing) existing.destroy();
    return new Chart(document.getElementById(canvasId), {
        type,
        data: {
            labels: Object.keys(dataMap),
            datasets: [{ label: "Count", data: Object.values(dataMap), backgroundColor: color, borderColor: "#23875A" }]
        },
        options: {
            responsive: true,
            plugins: { legend: { display: type === "doughnut" } },
            scales: type === "doughnut" ? {} : { y: { beginAtZero: true, ticks: { precision: 0 } } }
        }
    });
}

async function runEvaluation(e) {
    e.preventDefault();
    const out = document.getElementById("evalResult");
    try {
        const res = await api.post("/analytics/ai-evaluation", {
            tp: Number(document.getElementById("evTp").value || 0),
            fp: Number(document.getElementById("evFp").value || 0),
            tn: Number(document.getElementById("evTn").value || 0),
            fn: Number(document.getElementById("evFn").value || 0),
            modelName: "experimental-cv-baseline",
            datasetId: "manual-confusion-matrix"
        });
        const r = res.data;
        out.textContent = `Precision: ${r.precision} | Recall: ${r.recall} | F1: ${r.f1Score} | Accuracy: ${r.accuracy}`;
    } catch (err) {
        out.textContent = err.message;
    }
}

init();

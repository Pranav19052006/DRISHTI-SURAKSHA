import { api } from "./api.js";
import { createEl } from "./config.js";

export async function loadSystemHealthCard() {
    const section = document.getElementById("systemHealthSection");
    const body = document.getElementById("systemHealthBody");
    if (!section || !body) return;

    section.classList.remove("d-none");
    try {
        const res = await api.get("/system/health");
        const d = res.data;
        body.textContent = "";
        [
            ["Overall", d.overallStatus],
            ["Java Backend", d.javaBackend],
            ["MySQL Database", d.mysqlDatabase],
            ["Python AI", d.pythonAiService],
            ["Models Loaded", String(d.aiModelsLoaded ?? "—")]
        ].forEach(([k, v]) => {
            const col = createEl("div", "col-6 col-md-2");
            const box = createEl("div", "border rounded p-2");
            box.appendChild(createEl("div", "text-ds-secondary", k));
            box.appendChild(createEl("div", "fw-bold", v));
            col.appendChild(box);
            body.appendChild(col);
        });
    } catch (err) {
        body.textContent = err.message;
    }
}

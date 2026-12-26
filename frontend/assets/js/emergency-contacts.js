/* ============================================================================
   DRISHTI SURAKSHA — Emergency Contacts & Outgoing Call Administration
   ============================================================================ */

import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

let contactsCache = [];

async function init() {
    const user = await requireAuth(["ADMIN"]);
    if (!user) return;

    initNavigation(user, "Emergency Contacts & Call Routing");

    document.getElementById("editCategorySelect").addEventListener("change", () => {
        populateEditForm();
        loadHistory(document.getElementById("editCategorySelect").value);
    });
    document.getElementById("btnSaveContact").addEventListener("click", saveContact);

    await Promise.all([loadContacts(), loadProviderStatus(), loadCallLogs()]);
    await loadHistory(document.getElementById("editCategorySelect").value);
}

function showAlert(type, message) {
    const box = document.getElementById("contactsAlert");
    box.className = `alert alert-${type}`;
    box.textContent = message;
    box.classList.remove("d-none");
}

async function loadContacts() {
    try {
        const res = await api.get("/emergency-contacts");
        contactsCache = res.data || [];
        renderContactsTable();
        populateEditForm();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function renderContactsTable() {
    const tbody = document.getElementById("contactsTableBody");
    tbody.textContent = "";

    if (!contactsCache.length) {
        const tr = document.createElement("tr");
        const td = createEl("td", "text-center text-ds-secondary py-4", "No emergency contacts configured.");
        td.colSpan = 5;
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    contactsCache.forEach(c => {
        const tr = document.createElement("tr");
        tr.appendChild(createEl("td", "fw-semibold", c.contactCategory));
        tr.appendChild(createEl("td", "", c.contactName));
        tr.appendChild(createEl("td", "font-monospace", c.phoneNumber));

        const statusTd = document.createElement("td");
        statusTd.appendChild(createEl("span", statusBadgeClass(c.active ? "ACTIVE" : "INACTIVE"), c.active ? "ACTIVE" : "INACTIVE"));
        tr.appendChild(statusTd);

        const actionsTd = document.createElement("td");
        const btnEdit = createEl("button", "btn btn-sm btn-ds-outline me-1", "Edit");
        btnEdit.addEventListener("click", () => {
            document.getElementById("editCategorySelect").value = c.contactCategory;
            populateEditForm();
            loadHistory(c.contactCategory);
        });
        const btnTest = createEl("button", "btn btn-sm btn-ds-primary", "Test Call");
        btnTest.addEventListener("click", () => triggerTestCall(c.contactCategory));
        actionsTd.appendChild(btnEdit);
        actionsTd.appendChild(btnTest);
        tr.appendChild(actionsTd);

        tbody.appendChild(tr);
    });
}

function populateEditForm() {
    const cat = document.getElementById("editCategorySelect").value;
    const found = contactsCache.find(c => c.contactCategory === cat);
    if (found) {
        document.getElementById("editContactName").value = found.contactName || "";
        document.getElementById("editPhoneNumber").value = found.phoneNumber || "";
        document.getElementById("editContactActive").checked = Boolean(found.active);
    }
}

async function saveContact() {
    const cat = document.getElementById("editCategorySelect").value;
    const contactName = document.getElementById("editContactName").value.trim();
    const phoneNumber = document.getElementById("editPhoneNumber").value.trim();
    const active = document.getElementById("editContactActive").checked;

    if (!phoneNumber) {
        showAlert("warning", "Please enter a valid phone number.");
        return;
    }

    try {
        await api.put(`/emergency-contacts/${encodeURIComponent(cat)}`, {
            contactName: contactName || cat,
            phoneNumber,
            active
        });
        showAlert("success", `Updated ${cat} contact number to ${phoneNumber}.`);
        await Promise.all([loadContacts(), loadHistory(cat)]);
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function triggerTestCall(category) {
    if (!window.confirm(`Initiate test call to configured ${category} contact?`)) return;
    try {
        const res = await api.post(`/calls/test?category=${encodeURIComponent(category)}`, {});
        const data = res.data || {};
        showAlert("success", `Test call result (${data.callStatus}): ${data.callMode || "TEST_MODE"} (${data.providerReferenceId || "Logged"})`);
        await loadCallLogs();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function loadProviderStatus() {
    const box = document.getElementById("providerStatusBox");
    try {
        const res = await api.get("/calls/provider-status");
        const st = res.data || {};
        box.textContent = "";
        box.appendChild(createEl("div", "mb-1", `Calling Enabled: ${st.callingEnabled ? "YES" : "NO"}`));
        box.appendChild(createEl("div", "mb-1", `Calling Mode: ${st.mode || "TEST_MODE"}`));
        box.appendChild(createEl("div", "", `Twilio Credentials Configured: ${st.twilioConfigured ? "YES" : "NO (Simulation Mode)"}`));
    } catch (err) {
        box.textContent = `Unable to load provider status: ${err.message}`;
    }
}

async function loadCallLogs() {
    const tbody = document.getElementById("callLogsBody");
    try {
        const res = await api.get("/calls?page=0&size=15");
        const logs = (res.data && res.data.content) ? res.data.content : [];
        tbody.textContent = "";
        if (!logs.length) {
            const tr = document.createElement("tr");
            const td = createEl("td", "text-center text-ds-secondary py-3", "No call logs recorded yet.");
            td.colSpan = 5;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }
        logs.forEach(log => {
            const tr = document.createElement("tr");
            tr.appendChild(createEl("td", "small", log.incidentId ? `#${log.incidentId}` : "TEST"));
            tr.appendChild(createEl("td", "small fw-semibold", log.contactCategory));
            tr.appendChild(createEl("td", "small font-monospace", log.contactNumber || "-"));
            const stTd = document.createElement("td");
            stTd.appendChild(createEl("span", statusBadgeClass(log.callStatus), log.callStatus));
            tr.appendChild(stTd);
            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(log.attemptedAt)));
            tbody.appendChild(tr);
        });
    } catch (err) {
        tbody.textContent = "";
        const tr = document.createElement("tr");
        const td = createEl("td", "text-danger small py-3", err.message);
        td.colSpan = 5;
        tr.appendChild(td);
        tbody.appendChild(tr);
    }
}

async function loadHistory(category) {
    const tbody = document.getElementById("contactHistoryBody");
    try {
        const res = await api.get(`/emergency-contacts/${encodeURIComponent(category)}/history`);
        const rows = res.data || [];
        tbody.textContent = "";
        if (!rows.length) {
            const tr = document.createElement("tr");
            const td = createEl("td", "text-center text-ds-secondary py-3", "No changes recorded for this category.");
            td.colSpan = 4;
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }
        rows.forEach(r => {
            const tr = document.createElement("tr");
            tr.appendChild(createEl("td", "small fw-semibold", r.contactCategory));
            tr.appendChild(createEl("td", "small font-monospace", r.oldPhoneNumber || "-"));
            tr.appendChild(createEl("td", "small font-monospace", r.newPhoneNumber));
            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(r.changedAt)));
            tbody.appendChild(tr);
        });
    } catch (err) {
        tbody.textContent = "";
    }
}

init();

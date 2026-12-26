import { api } from "./api.js";
import { requireAuth } from "./auth.js";
import { createEl, formatUtcDate, statusBadgeClass } from "./config.js";
import { initNavigation } from "./navigation.js";

async function init() {
    const user = await requireAuth(["ADMIN"]);
    if (!user) return;
    initNavigation(user, "User Management");

    document.getElementById("createUserForm").addEventListener("submit", handleCreateUser);
    await loadUsers();
}

async function loadUsers() {
    const tbody = document.getElementById("usersTableBody");
    try {
        const res = await api.get("/users?size=50");
        const items = (res.data && res.data.content) ? res.data.content : [];
        tbody.textContent = "";

        items.forEach(u => {
            const tr = createEl("tr");
            tr.appendChild(createEl("td", "fw-semibold", u.fullName));
            tr.appendChild(createEl("td", "small", u.email));
            tr.appendChild(createEl("td", "", u.role));

            const stTd = createEl("td");
            stTd.appendChild(createEl("span", statusBadgeClass(u.accountStatus), u.accountStatus));
            tr.appendChild(stTd);

            tr.appendChild(createEl("td", "small text-ds-secondary", formatUtcDate(u.createdAt)));

            const actTd = createEl("td", "d-flex gap-1");
            const nextStatus = u.accountStatus === "ACTIVE" ? "INACTIVE" : "ACTIVE";
            const btn = createEl("button", "btn btn-sm btn-ds-outline", nextStatus === "ACTIVE" ? "Activate" : "Deactivate");
            btn.addEventListener("click", () => updateStatus(u.id, nextStatus));
            actTd.appendChild(btn);
            tr.appendChild(actTd);

            tbody.appendChild(tr);
        });
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function handleCreateUser(e) {
    e.preventDefault();
    try {
        await api.post("/users", {
            fullName: document.getElementById("usrName").value.trim(),
            email: document.getElementById("usrEmail").value.trim(),
            phoneNumber: document.getElementById("usrPhone").value.trim() || null,
            role: document.getElementById("usrRole").value,
            password: document.getElementById("usrPassword").value
        });
        e.target.reset();
        showAlert("success", "User provisioned successfully.");
        await loadUsers();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

async function updateStatus(id, accountStatus) {
    try {
        await api.patch(`/users/${id}/status`, { accountStatus });
        showAlert("success", `User status updated to ${accountStatus}.`);
        await loadUsers();
    } catch (err) {
        showAlert("danger", err.message);
    }
}

function showAlert(type, msg) {
    const box = document.getElementById("usersAlert");
    box.className = `alert alert-${type}`;
    box.textContent = msg;
    box.classList.remove("d-none");
}

init();

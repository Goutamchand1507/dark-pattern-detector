const API = "";
let selectedMode = "url";
let refreshTimer = null;

const $ = (id) => document.getElementById(id);

function showMessage(message, type = "") {
    const el = $("scanMessage");
    el.textContent = message;
    el.className = "scan-message " + type;
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;",
        '"': "&quot;", "'": "&#39;"
    })[char]);
}

function formatDate(value) {
    if (!value) return "—";
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? value :
        date.toLocaleString([], { dateStyle: "medium", timeStyle: "short" });
}

function modeName(mode) {
    return ({ url: "Website URL", flow: "User flow", clean: "Clean demo", demo: "Dark demo" })[mode] || mode;
}

function reportUrl(id) {
    return `/reports/${encodeURIComponent(id)}`;
}

async function loadHistory() {
    try {
        const response = await fetch(`${API}/api/history`, { cache: "no-store" });
        if (!response.ok) throw new Error("Could not load scan history.");
        const rows = await response.json();

        const completed = rows.filter(row => row.status === "completed");
        const totalFindings = completed.reduce((sum, row) => {
            try {
                return sum + JSON.parse(row.findings_json || "[]")
                    .reduce((n, item) => n + Number(item.count || 0), 0);
            } catch { return sum; }
        }, 0);
        const scores = completed.map(row => row.score).filter(score => score !== null && score !== undefined);

        $("totalScans").textContent = rows.length;
        $("completedScans").textContent = completed.length;
        $("patternsDetected").textContent = totalFindings;
        $("averageScore").textContent = scores.length
            ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length) + "/100"
            : "—";

        const body = $("historyBody");
        if (!rows.length) {
            body.innerHTML = '<tr><td colspan="7" class="empty-state">No scans yet. Start your first scan above.</td></tr>';
        } else {
            body.innerHTML = rows.map(row => {
                const status = String(row.status || "queued").toLowerCase();
                const score = row.score === null || row.score === undefined ? "—" : `${row.score}/100`;
                const report = status === "completed" && row.report_html
                    ? `<a class="report-link" href="${reportUrl(row.id)}" target="_blank" rel="noopener">View report ↗</a>`
                    : "—";
                return `<tr>
                    <td class="scan-id">${escapeHtml(row.id)}</td>
                    <td>${escapeHtml(modeName(row.mode))}</td>
                    <td>${escapeHtml(formatDate(row.created_at))}</td>
                    <td><span class="status-pill ${escapeHtml(status)}">${escapeHtml(status)}</span></td>
                    <td class="score">${escapeHtml(score)}</td>
                    <td>${escapeHtml(row.grade || "—")}</td>
                    <td>${report}</td>
                </tr>`;
            }).join("");
        }
        $("historyFooter").textContent = `Showing ${rows.length} most recent scan${rows.length === 1 ? "" : "s"}`;
    } catch (error) {
        $("historyBody").innerHTML = `<tr><td colspan="7" class="empty-state">${escapeHtml(error.message)}</td></tr>`;
    }
}

async function submitScan(mode, target = "") {
    const button = $("startScan");
    button.disabled = true;
    showMessage("Submitting scan to the Java analysis engine...");

    try {
        const response = await fetch(`${API}/api/scan`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ mode, target })
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || "Could not start scan.");

        showMessage(`Scan ${data.id} accepted. Waiting for analysis...`, "success");
        await loadHistory();

        if (refreshTimer) clearInterval(refreshTimer);
        let attempts = 0;
        refreshTimer = setInterval(async () => {
            attempts++;
            await loadHistory();
            try {
                const statusResponse = await fetch(`${API}/api/scan/${encodeURIComponent(data.id)}`);
                const statusData = await statusResponse.json();
                if (statusData.status === "completed") {
                    clearInterval(refreshTimer);
                    showMessage(`Scan completed. Score: ${statusData.score ?? "—"}/100 — ${statusData.grade || "Report ready"}.`, "success");
                    await loadHistory();
                } else if (statusData.status === "failed") {
                    clearInterval(refreshTimer);
                    showMessage(`Scan failed: ${statusData.error || "Unknown error"}`, "error");
                    await loadHistory();
                } else if (attempts >= 310) {
                    clearInterval(refreshTimer);
                    showMessage("Scan is taking longer than expected. Refresh history to check its status.");
                }
            } catch {
                // The next poll will retry.
            }
        }, 2000);
    } catch (error) {
        showMessage(error.message, "error");
    } finally {
        button.disabled = false;
    }
}

document.querySelectorAll(".scan-tab").forEach(tab => {
    tab.addEventListener("click", () => {
        selectedMode = tab.dataset.mode;
        document.querySelectorAll(".scan-tab").forEach(item =>
            item.classList.toggle("active", item === tab)
        );
        $("urlField").classList.toggle("hidden", selectedMode !== "url");
        $("flowField").classList.toggle("hidden", selectedMode !== "flow");
        $("startScan").innerHTML = selectedMode === "flow"
            ? 'Analyze user flow <span>→</span>'
            : 'Analyze website <span>→</span>';
        showMessage("");
    });
});

$("startScan").addEventListener("click", () => {
    let target = "";
    if (selectedMode === "url") {
        target = $("target").value.trim();
        if (!target) return showMessage("Enter a website URL first.", "error");
    } else {
        target = $("flowTarget").value.split(/[\n,]+/).map(s => s.trim()).filter(Boolean).join(",");
        if (!target) return showMessage("Enter at least one URL for the user flow.", "error");
    }
    submitScan(selectedMode, target);
});

$("cleanDemo").addEventListener("click", () => submitScan("clean"));
$("darkDemo").addEventListener("click", () => submitScan("demo"));
$("refreshHistory").addEventListener("click", loadHistory);

loadHistory();
setInterval(loadHistory, 15000);

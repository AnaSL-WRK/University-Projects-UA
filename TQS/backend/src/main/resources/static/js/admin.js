const API_BASE = window.API_BASE || "";

// --- DOM refs ---
const daysSelect   = document.getElementById("days");
const bucketSelect = document.getElementById("bucket");
const limitSelect  = document.getElementById("limit");
const reloadBtn    = document.getElementById("reload");

const whoamiEl         = document.getElementById("whoami");
const errorEl          = document.getElementById("error");
const bookingsRangeEl  = document.getElementById("bookings-range");
const revenueRangeEl   = document.getElementById("revenue-range");
const bucketPill1El    = document.getElementById("bucket-pill-1");
const bucketPill2El    = document.getElementById("bucket-pill-2");

const cActiveUsersEl    = document.getElementById("c-active-users");
const cActiveUsersHint  = document.getElementById("c-active-users-hint");
const cActiveListingsEl = document.getElementById("c-active-listings");
const cTotalBookingsEl  = document.getElementById("c-total-bookings");
const cTotalRevenueEl   = document.getElementById("c-total-revenue");

const topEquipmentsTbody = document.getElementById("top-equipments");
const topOwnersTbody     = document.getElementById("top-owners");

let bookingsChart = null;
let revenueChart  = null;

// ------------------ HELPERS ------------------

function formatCentsToEUR(cents) {
  const euros = (Number(cents) || 0) / 100;
  return euros.toLocaleString("pt-PT", { style: "currency", currency: "EUR" });
}

function safeText(value, fallback = "—") {
  if (value === null || value === undefined) return fallback;
  const s = String(value);
  return s.trim() ? s : fallback;
}

function showError(msg) {
  if (!errorEl) return;
  errorEl.style.display = "block";
  errorEl.textContent = msg || "Ocorreu um erro.";
}

function clearError() {
  if (!errorEl) return;
  errorEl.style.display = "none";
  errorEl.textContent = "";
}

function getCurrentUserFromStorage() {
  try {
    const raw = localStorage.getItem("currentUser");
    return raw ? JSON.parse(raw) : null;
  } catch (_) {
    return null;
  }
}

function renderWhoAmI() {
  if (!whoamiEl) return;

  const u = getCurrentUserFromStorage();
  if (!u) {
    whoamiEl.textContent = "";
    return;
  }

  const roles = [];
  if (u.isAdmin) roles.push("Admin");
  if (u.isOwner) roles.push("Owner");
  if (u.isRenter) roles.push("Renter");

  whoamiEl.textContent =
    `${u.name || u.email || "Utilizador"}${roles.length ? " • " + roles.join(" / ") : ""}`;
}

function setLoading(isLoading) {
  if (!reloadBtn) return;
  reloadBtn.disabled = !!isLoading;
  reloadBtn.textContent = isLoading ? "A carregar..." : "Reload";
}

// ------------------ API ------------------

async function fetchDashboard({ days, bucket, limit }) {
  const url = new URL(`${API_BASE}/admin/dashboard`, window.location.origin);
  url.searchParams.set("days", String(days));
  url.searchParams.set("bucket", bucket);
  url.searchParams.set("limit", String(limit));

  if (typeof authFetch !== "function") {
    throw new Error("authFetch não está definido. Confirma que o js/auth.js está a ser carregado antes do admin.js.");
  }

  const res = await authFetch(url.toString());

  if (!res.ok) {
    const txt = await res.text().catch(() => "");
    throw new Error(`Erro a carregar dashboard (HTTP ${res.status}). ${txt}`.trim());
  }

  return await res.json();
}

// ------------------ RENDER ------------------

function renderCards(payload) {
  const c = payload.cards || {};

  if (cActiveUsersEl)    cActiveUsersEl.textContent = safeText(c.activeUsers, "0");
  if (cActiveUsersHint)  cActiveUsersHint.textContent = `Bookings start in last ${payload.activeWindowDays} days`;
  if (cActiveListingsEl) cActiveListingsEl.textContent = safeText(c.activeListings, "0");
  if (cTotalBookingsEl)  cTotalBookingsEl.textContent = safeText(c.totalBookings, "0");
  if (cTotalRevenueEl)   cTotalRevenueEl.textContent = formatCentsToEUR(c.totalTransactionValueCents);
}

function upsertLineChart(existingChart, canvasId, labels, data, datasetLabel, yLabel) {
  const canvas = document.getElementById(canvasId);
  if (!canvas) return existingChart;

  if (!window.Chart) {
    showError("Chart.js não está disponível.");
    return existingChart;
  }

  if (!existingChart) {
    const ctx = canvas.getContext("2d");

    return new Chart(ctx, {
      type: "line",
      data: {
        labels,
        datasets: [{
          label: datasetLabel,
          data,
          borderWidth: 2,
          tension: 0.25,
          pointRadius: 0
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: true },
          tooltip: { enabled: true }
        },
        scales: {
          y: {
            beginAtZero: true,
            title: yLabel ? { display: true, text: yLabel } : { display: false }
          }
        }
      }
    });
  }

  existingChart.data.labels = labels;
  existingChart.data.datasets[0].data = data;
  existingChart.update();

  return existingChart;
}

function renderCharts(payload) {
  const bucket = payload.bucket || (bucketSelect ? bucketSelect.value : "DAY");
  const rangeLabel = payload.rangeLabel || "";

  if (bookingsRangeEl) bookingsRangeEl.textContent = rangeLabel;
  if (revenueRangeEl) revenueRangeEl.textContent = rangeLabel;

  if (bucketPill1El) bucketPill1El.textContent = safeText(bucket, "—");
  if (bucketPill2El) bucketPill2El.textContent = safeText(bucket, "—");

  const bookingsSeries = Array.isArray(payload.bookingsOverTime) ? payload.bookingsOverTime : [];
  const revenueSeries  = Array.isArray(payload.revenueOverTime) ? payload.revenueOverTime : [];

  const bookingsLabels = bookingsSeries.map(p => p.label);
  const bookingsData   = bookingsSeries.map(p => Number(p.value) || 0);

  const revenueLabels = revenueSeries.map(p => p.label);
  const revenueData   = revenueSeries.map(p => (Number(p.value) || 0) / 100);

  bookingsChart = upsertLineChart(
    bookingsChart,
    "bookingsChart",
    bookingsLabels,
    bookingsData,
    "Bookings",
    "Count"
  );

  revenueChart = upsertLineChart(
    revenueChart,
    "revenueChart",
    revenueLabels,
    revenueData,
    "Revenue (€)",
    "EUR"
  );
}

//top equipments: most bookings then rev
function renderTopEquipments(rows) {
    console.log("topEquipments raw:", rows);
  if (!topEquipmentsTbody) return;
  topEquipmentsTbody.innerHTML = "";

  // 5 columns (Equipment, Category, Owner, Bookings, Revenue)
  if (!Array.isArray(rows) || rows.length === 0) {
    topEquipmentsTbody.innerHTML = `<tr><td colspan="5" class="muted">Sem dados.</td></tr>`;
    return;
  }

 const sorted = [...rows].sort((a, b) => {
  const bookA = Number(a.bookingsCount) || 0;
  const bookB = Number(b.bookingsCount) || 0;
  if (bookB !== bookA) return bookB - bookA;

  const revA = Number(a.revenueCents) || 0;
  const revB = Number(b.revenueCents) || 0;
  if (revB !== revA) return revB - revA;

  return String(a.name || "").localeCompare(String(b.name || ""), "pt-PT");
});

  sorted.forEach(r => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${safeText(r.name, `#${safeText(r.equipmentId)}`)}</td>
      <td>${safeText(r.category)}</td>
      <td class="muted">${safeText(r.ownerName, `Owner #${safeText(r.ownerId)}`)}</td>
      <td>${safeText(r.bookingsCount, "0")}</td>
      <td>${formatCentsToEUR(r.revenueCents)}</td>
    `;
    topEquipmentsTbody.appendChild(tr);
  });
}

//top owners: most rev then bookings
function renderTopOwners(rows) {
  if (!topOwnersTbody) return;
  topOwnersTbody.innerHTML = "";

  //4 columns (Owner, Listings, Bookings, Revenue)
  if (!Array.isArray(rows) || rows.length === 0) {
    topOwnersTbody.innerHTML = `<tr><td colspan="4" class="muted">Sem dados.</td></tr>`;
    return;
  }
const sorted = [...rows].sort((a, b) => {
  const revA = Number(a.revenueCents) || 0;
  const revB = Number(b.revenueCents) || 0;
  if (revB !== revA) return revB - revA;

  const bookA = Number(a.bookingsCount ?? a.bookings) || 0;
  const bookB = Number(b.bookingsCount ?? b.bookings) || 0;
  if (bookB !== bookA) return bookB - bookA;

  const nameA = a.ownerName ?? a.name ?? a.email ?? "";
  const nameB = b.ownerName ?? b.name ?? b.email ?? "";
  return String(nameA).localeCompare(String(nameB), "pt-PT");
});

sorted.forEach(r => {
    const ownerName = r.ownerName ?? r.name ?? r.email ?? null;
    const listings  = r.listingsCount ?? r.listings ?? null;
    const bookings  = r.bookingsCount ?? r.bookings ?? null;

    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${safeText(ownerName, `Owner #${safeText(r.ownerId)}`)}</td>
      <td>${safeText(listings, "0")}</td>
      <td>${safeText(bookings, "0")}</td>
      <td>${formatCentsToEUR(r.revenueCents)}</td>
    `;
    topOwnersTbody.appendChild(tr);
  });
}

function renderTables(payload) {
  renderTopEquipments(payload.topEquipments);
  renderTopOwners(payload.topOwners);
}

// ------------------ LOAD ------------------

async function reloadDashboard() {
  clearError();
  setLoading(true);

  const days = Number(daysSelect ? daysSelect.value : 30) || 30;
  const bucket = bucketSelect ? bucketSelect.value : "DAY";
  const limit = Number(limitSelect ? limitSelect.value : 5) || 5;

  try {
    const payload = await fetchDashboard({ days, bucket, limit });

    renderCards(payload);
    renderCharts(payload);
    renderTables(payload);
  } finally {
    setLoading(false);
  }
}

window.addEventListener("DOMContentLoaded", async () => {
  if (typeof initRoleBasedHeader === "function") {
    initRoleBasedHeader();
  }
  if (typeof requireRoleForPage === "function") {
    requireRoleForPage({ requireLogin: true, admin: true });
  } else {

    window.location.href = "login.html";
    return;
  }

  renderWhoAmI();

  if (reloadBtn) {
    reloadBtn.addEventListener("click", () => {
      reloadDashboard().catch(err => {
        console.error(err);
        showError(err.message || "Erro ao carregar dashboard.");
      });
    });
  }

  try {
    await reloadDashboard();
  } catch (err) {
    console.error(err);
    showError(err.message || "Erro ao carregar dashboard.");
  }
});

const API_BASE = "";
const CURRENT_USER_ID = getCurrentUserId();
if (!CURRENT_USER_ID) {
  window.location.href = "login.html";
}

const filterForm = document.getElementById("booking-filter-form");
const statusSelect = document.getElementById("status-filter");
const statusText = document.getElementById("booking-status-text");
const resultsEl = document.getElementById("booking-results");

let currentStatusFilter = "";

function nice(text) {
  return text
    ? text.replace(/_/g, " ").toLowerCase().replace(/(^|\s)\S/g, s => s.toUpperCase())
    : "";
}

function formatDate(iso) {
  if (!iso) return "-";
  return iso;
}

function statusLabel(status) {
  switch (status) {
    case "PENDING":   return "Pendente";
    case "CONFIRMED": return "Aceite";
    case "CANCELLED": return "Cancelada";
    default:          return status || "-";
  }
}

function statusClass(status) {
  switch (status) {
    case "PENDING":   return "badge badge-pending";
    case "CONFIRMED": return "badge badge-accepted";
    case "CANCELLED": return "badge badge-cancelled";
    default:          return "badge";
  }
}

/* ========================= LOAD BOOKINGS ========================= */

async function loadBookings() {
  resultsEl.innerHTML = "";
  statusText.textContent = "A carregar pedidos...";

  let url = `${API_BASE}/owner/bookings?ownerId=${CURRENT_USER_ID}`;
  if (currentStatusFilter) {
    url += `&status=${encodeURIComponent(currentStatusFilter)}`;
  }

  try {
    const res = await authFetch(url);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const bookings = await res.json();

    if (!Array.isArray(bookings) || bookings.length === 0) {
      resultsEl.innerHTML = "<p>Sem pedidos para mostrar.</p>";
      statusText.textContent = "Sem resultados.";
      return;
    }

    bookings.sort((a, b) =>
      (a.startDate || "").localeCompare(b.startDate || "")
    );

    statusText.textContent = `Encontrados ${bookings.length} pedidos.`;
    renderBookings(bookings);

  } catch (err) {
    console.error(err);
    statusText.textContent = "Erro ao carregar pedidos.";
    resultsEl.innerHTML = "";
  }
}

/* ========================= RENDER ========================= */

function renderBookings(list) {
  resultsEl.innerHTML = "";

  list.forEach(b => {
    const equip  = b.equipment || {};
    const renter = b.renter   || {};
    const price  = equip.hourRate ?? equip.hourlyRate ?? "—";

    let coverSrc = null;
    if (Array.isArray(equip.images) && equip.images.length > 0) {
      const coverImg = equip.images.find(img => img.cover) || equip.images[0];
      if (coverImg && coverImg.imageUrl) {
        coverSrc = coverImg.imageUrl.startsWith("http")
          ? coverImg.imageUrl
          : `${API_BASE}${coverImg.imageUrl}`;
      }
    }

    const card = document.createElement("div");
    card.className = "item-card owner-item-card booking-item-card";

    card.innerHTML = `
      <div class="owner-item-main">
        ${
          coverSrc
            ? `<div class="owner-item-thumb" style="background-image:url('${coverSrc}')"></div>`
            : `<div class="owner-item-thumb owner-item-thumb--empty"></div>`
        }

        <div class="owner-item-info">
          <h3>${equip.name || `Equipamento #${equip.id ?? "?"}`}</h3>

          <p class="muted">
            <strong>De:</strong> ${formatDate(b.startDate)}
            &nbsp;–&nbsp;
            <strong>Até:</strong> ${formatDate(b.endDate)}
          </p>

          <p>
            <strong>Utilizador:</strong>
            ${renter.name || `User #${renter.id ?? "?"}`}
            ${renter.email ? ` &lt;${renter.email}&gt;` : ""}
          </p>

          <p>
            <strong>Preço base:</strong> ${price} € / hora
          </p>

          <p>
            <strong>Estado:</strong>
            <span class="${statusClass(b.status)}">
              ${statusLabel(b.status)}
            </span>
          </p>

          ${
            b.paymentStatus
              ? `
                <p>
                  <strong>Caução:</strong>
                  <span class="${statusClass(b.paymentStatus)}">
                    ${statusLabel(b.paymentStatus)}
                  </span>
                </p>
              `
              : ""
          }
        </div>
      </div>

      <div class="owner-item-actions">
        ${
          b.status === "PENDING"
            ? `
              <button type="button" class="btn-secondary btn-approve">
                Aceitar
              </button>
              <button type="button" class="btn-danger btn-reject">
                Recusar
              </button>
            `
            : ""
        }

        ${
          b.status === "CANCELLED" && b.paymentStatus === "SUCCESS"
            ? `
              <button type="button" class="btn-secondary btn-refund">
                Devolver Caução
              </button>
            `
            : ""
        }
      </div>
    `;

    // Botões existentes
    if (b.status === "PENDING") {
      const approveBtn = card.querySelector(".btn-approve");
      const rejectBtn  = card.querySelector(".btn-reject");

      approveBtn.addEventListener("click", () => handleApprove(b.id));
      rejectBtn.addEventListener("click", () => handleReject(b.id));
    }

    // 🔹 NOVO: refund
    if (b.status === "CANCELLED" && b.paymentStatus === "SUCCESS") {
      const refundBtn = card.querySelector(".btn-refund");
      refundBtn.addEventListener("click", () => handleRefund(b.id));
    }

    resultsEl.appendChild(card);
  });
}

/* ========================= ACTIONS ========================= */

async function handleApprove(bookingId) {
  const ok = window.confirm("Queres aceitar este pedido de reserva?");
  if (!ok) return;

  try {
    const res = await authFetch(
      `${API_BASE}/bookings/${bookingId}/approve?ownerId=${CURRENT_USER_ID}`,
      { method: "PATCH" }
    );

    if (!res.ok) {
      const txt = await res.text();
      alert("Erro ao aprovar: " + txt);
      return;
    }

    await loadBookings();
  } catch (err) {
    console.error(err);
    alert("Erro de comunicação ao aprovar o pedido.");
  }
}

async function handleReject(bookingId) {
  const ok = window.confirm("Queres recusar este pedido de reserva?");
  if (!ok) return;

  try {
    const res = await authFetch(
      `${API_BASE}/bookings/${bookingId}/reject?ownerId=${CURRENT_USER_ID}`,
      { method: "PATCH" }
    );

    if (!res.ok) {
      const txt = await res.text();
      alert("Erro ao recusar: " + txt);
      return;
    }

    await loadBookings();
  } catch (err) {
    console.error(err);
    alert("Erro de comunicação ao recusar o pedido.");
  }
}

/* ========================= REFUND ========================= */

async function handleRefund(bookingId) {
  const ok = window.confirm("Confirmas a devolução da caução?");
  if (!ok) return;

  try {
    const res = await authFetch(
      `${API_BASE}/payments/refund/${bookingId}`,
      { method: "POST" }
    );

    if (!res.ok) {
      const msg = await res.text();
      alert(msg || "Não foi possível devolver a caução.");
      return;
    }

    alert("Caução devolvida com sucesso.");
    await loadBookings();

  } catch (err) {
    console.error(err);
    alert("Erro de comunicação ao devolver a caução.");
  }
}

/* ========================= FILTER ========================= */

filterForm.addEventListener("submit", (ev) => {
  ev.preventDefault();
  currentStatusFilter = statusSelect.value || "";
  loadBookings();
});

/* ========================= INIT ========================= */

window.addEventListener("DOMContentLoaded", async () => {
  initRoleBasedHeader();
  requireRoleForPage({ requireLogin: true, owner: true });
  loadBookings();
});

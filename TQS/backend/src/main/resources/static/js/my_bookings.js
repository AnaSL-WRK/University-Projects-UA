const API_BASE = "";    
const CURRENT_USER_ID = getCurrentUserId();
if (!CURRENT_USER_ID) {
  window.location.href = "login.html";
}

const filterForm    = document.getElementById("booking-filter-form");
const statusSelect  = document.getElementById("status-filter");
const statusText    = document.getElementById("my-bookings-status");

const resultsActiveEl = document.getElementById("my-bookings-active");
const resultsPastEl   = document.getElementById("my-bookings-past");

let currentStatusFilter = "";

// ---- ELEMENTOS DO MODAL DE FEEDBACK ----
const feedbackModal        = document.getElementById("feedback-modal");
const feedbackForm         = document.getElementById("feedback-form");
const feedbackMessage      = document.getElementById("feedback-message");
const feedbackRatingInput  = document.getElementById("feedback-rating");
const feedbackCommentInput = document.getElementById("feedback-comment");
const feedbackCloseBtn     = document.getElementById("feedback-close");
const feedbackStarsRow     = document.getElementById("feedback-stars");

let currentFeedbackBookingId = null;  // booking que está a ser avaliado

// ------------------ HELPERS GERAIS ------------------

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
    case "PAST":      return "Concluída";
    default:          return status || "-";
  }
}

function statusClass(status) {
  switch (status) {
    case "PENDING":   return "badge badge-pending";
    case "CONFIRMED": return "badge badge-accepted";
    case "CANCELLED": return "badge badge-cancelled";
    case "PAST":      return "badge badge-past";
    default:          return "badge";
  }
}

// ------------------ FEEDBACK MODAL ------------------

function openFeedbackModal(booking) {
  if (!feedbackModal) return;

  currentFeedbackBookingId = booking.id;
  feedbackMessage.textContent = "";

  // Preencher rating & comment se já existirem
  const existingRating   = booking.rating ?? 0;
  const existingComment  = booking.feedbackComment ?? "";

  feedbackRatingInput.value  = existingRating;
  feedbackCommentInput.value = existingComment;

  // Atualizar visual das estrelas
  updateStarsVisual(existingRating);

  feedbackModal.classList.remove("hidden");
}

function closeFeedbackModal() {
  if (!feedbackModal) return;
  feedbackModal.classList.add("hidden");
  currentFeedbackBookingId = null;
  feedbackMessage.textContent = "";
}

// Atualiza classes das estrelas conforme o valor selecionado
function updateStarsVisual(selectedValue) {
  if (!feedbackStarsRow) return;
  const stars = feedbackStarsRow.querySelectorAll(".star");
  stars.forEach(star => {
    const v = Number(star.getAttribute("data-value"));
    if (v <= selectedValue) {
      star.classList.add("star-selected");
    } else {
      star.classList.remove("star-selected");
    }
  });
}

// handler para clique nas estrelas (1..5)
function setupStarClicks() {
  if (!feedbackStarsRow) return;
  const stars = feedbackStarsRow.querySelectorAll(".star");
  stars.forEach(star => {
    star.addEventListener("click", () => {
      const v = Number(star.getAttribute("data-value") || "0");
      feedbackRatingInput.value = String(v);
      updateStarsVisual(v);
    });
  });
}

// ------------------ CARDS / BOOKINGS ------------------

//cria um card DOM para uma booking
function createBookingCard(b) {
  const equip  = b.equipment || {};
  const owner  = equip.ownerId ? `Owner #${equip.ownerId}` : "";
  const price  = equip.hourRate ?? equip.hourlyRate ?? "—";

  // cover image
  let coverSrc = null;
  if (Array.isArray(equip.images) && equip.images.length > 0) {
    const coverImg = equip.images.find(img => img.cover) || equip.images[0];
    if (coverImg && coverImg.imageUrl) {
      coverSrc = coverImg.imageUrl.startsWith("http")
        ? coverImg.imageUrl
        : `${API_BASE}${coverImg.imageUrl}`;
    }
  }

  // texto de avaliação, se houver
  let feedbackTextHtml = "";
  if (b.status === "PAST" && b.rating != null) {
    feedbackTextHtml = `
      <p>
        <strong>Avaliação:</strong> ${b.rating} / 5
      </p>
      ${
        b.feedbackComment
          ? `<p class="muted">"${b.feedbackComment}"</p>`
          : ""
      }
    `;
  }

  const card = document.createElement("div");
  card.className = "item-card owner-item-card booking-item-card user-booking-card";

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
          <strong>Categoria:</strong> ${equip.category || "-"}
        </p>

        <p>
          <strong>Distrito:</strong> ${equip.district ? nice(equip.district) : "-"}
        </p>

        ${
          owner
            ? `<p><strong>Owner:</strong> ${owner}</p>`
            : ""
        }

        <p>
          <strong>Preço base:</strong> ${price} € / hora
        </p>

        <p>
          <strong>Estado:</strong>
          <span class="${statusClass(b.status)}">
            ${statusLabel(b.status)}
          </span>
        </p>

        ${feedbackTextHtml}
      </div>
    </div>

    <div class="owner-item-actions user-booking-actions">
      ${
        (b.status === "PENDING" || b.status === "CONFIRMED")
          ? `<button type="button" class="btn-danger btn-cancel">Cancelar</button>`
          : (b.status === "PAST"
              ? `<button type="button" class="btn-secondary btn-feedback">
                   ${b.rating != null ? "Editar feedback" : "Deixar feedback"}
                 </button>`
              : ""
            )
      }
    </div>
  `;

  // cancelar reserva se for PENDING ou CONFIRMED
  if (b.status === "PENDING" || b.status === "CONFIRMED") {
    const cancelBtn = card.querySelector(".btn-cancel");
    if (cancelBtn) {
      cancelBtn.addEventListener("click", () => handleCancelBooking(b.id));
    }
  }

  // abrir modal de feedback se for PAST
  if (b.status === "PAST") {
    const feedbackBtn = card.querySelector(".btn-feedback");
    if (feedbackBtn) {
      feedbackBtn.addEventListener("click", () => openFeedbackModal(b));
    }
  }

  return card;
}

//reservas deste user
async function loadMyBookings() {
  resultsActiveEl.innerHTML = "";
  resultsPastEl.innerHTML   = "";
  statusText.textContent = "A carregar as tuas reservas...";

  let url = `${API_BASE}/bookings/user?userId=${CURRENT_USER_ID}`;

  try {
    const res = await authFetch(url);
    if (!res.ok) throw new Error("HTTP " + res.status);
    let bookings = await res.json();

    if (!Array.isArray(bookings) || bookings.length === 0) {
      resultsActiveEl.innerHTML = "<p>Não tens reservas ativas.</p>";
      resultsPastEl.innerHTML   = "<p>Não tens reservas passadas.</p>";
      statusText.textContent = "Sem resultados.";
      return;
    }

    //aplica filtro de estado se escolhido (inclui PAST)
    if (currentStatusFilter) {
      bookings = bookings.filter(b => b.status === currentStatusFilter);
    }

    if (bookings.length === 0) {
      resultsActiveEl.innerHTML = "<p>Não tens reservas com este filtro.</p>";
      resultsPastEl.innerHTML   = "";
      statusText.textContent = "Sem resultados para o filtro aplicado.";
      return;
    }

    renderBookingsGrouped(bookings);

  } catch (err) {
    console.error(err);
    statusText.textContent = "Erro ao carregar as reservas.";
    resultsActiveEl.innerHTML = "";
    resultsPastEl.innerHTML   = "";
  }
}

//desenhar cards,separar ativa vs passada
function renderBookingsGrouped(list) {
  resultsActiveEl.innerHTML = "";
  resultsPastEl.innerHTML   = "";

  const active = [];
  const past   = [];

  list.forEach(b => {
    if (b.status === "PAST") {
      past.push(b);
    } else {
      // PENDING, CONFIRMED, CANCELLED  vão para ativas
      active.push(b);
    }
  });

  //ordenar por data
  active.sort((a, b) => (a.startDate < b.startDate ? 1 : -1));
  past.sort((a, b) => (a.startDate < b.startDate ? 1 : -1));

  if (active.length === 0) {
    resultsActiveEl.innerHTML = "<p>Não tens reservas ativas com este filtro.</p>";
  } else {
    active.forEach(b => {
      const card = createBookingCard(b);
      resultsActiveEl.appendChild(card);
    });
  }

  if (past.length === 0) {
    resultsPastEl.innerHTML = "<p>Não tens reservas passadas com este filtro.</p>";
  } else {
    past.forEach(b => {
      const card = createBookingCard(b);
      resultsPastEl.appendChild(card);
    });
  }

  statusText.textContent =
    `Encontradas ${list.length} reservas (Ativas: ${active.length}, Passadas: ${past.length}).`;
}

//cancelar reserva
async function handleCancelBooking(bookingId) {
  const ok = window.confirm("Tens a certeza que queres cancelar esta reserva?");
  if (!ok) return;

  try {
    const res = await authFetch(
      `${API_BASE}/bookings/${bookingId}?userId=${CURRENT_USER_ID}`,
      { method: "DELETE" }
    );

    if (!res.ok && res.status !== 204) {
      const txt = await res.text();
      alert("Erro ao cancelar reserva: " + txt);
      return;
    }

    alert("Reserva cancelada com sucesso.");
    loadMyBookings();

  } catch (err) {
    console.error(err);
    alert("Ocorreu um erro ao comunicar com o servidor ao cancelar a reserva.");
  }
}

// enviar feedback
async function handleFeedbackSubmit(ev) {
  ev.preventDefault();

  if (!currentFeedbackBookingId) {
    feedbackMessage.textContent = "Erro: reserva inválida.";
    return;
  }

  const rating  = Number(feedbackRatingInput.value || "0");
  const comment = (feedbackCommentInput.value || "").trim();

  if (Number.isNaN(rating) || rating < 0 || rating > 5) {
    feedbackMessage.textContent = "A classificação deve ser um número entre 0 e 5.";
    return;
  }

  try {
    const res = await authFetch(
      `${API_BASE}/bookings/${currentFeedbackBookingId}/feedback`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ rating, comment })
      }
    );

    if (!res.ok) {
      const txt = await res.text();
      feedbackMessage.textContent = "Erro ao guardar feedback: " + txt;
      return;
    }

    feedbackMessage.textContent = "Feedback guardado com sucesso!";

    // recarregar lista para atualizar ratings
    loadMyBookings();

    setTimeout(() => {
      closeFeedbackModal();
    }, 1500);

  } catch (err) {
    console.error(err);
    feedbackMessage.textContent =
      "Ocorreu um erro ao comunicar com o servidor ao guardar o feedback.";
  }
}

//filtro
filterForm.addEventListener("submit", (ev) => {
  ev.preventDefault();
  currentStatusFilter = statusSelect.value || "";
  loadMyBookings();
});

// load inicial
window.addEventListener("DOMContentLoaded", () => {
  initRoleBasedHeader();
  requireRoleForPage({ requireLogin: true, renter: true});

  loadMyBookings();
  setupStarClicks();

  if (feedbackCloseBtn) {
    feedbackCloseBtn.addEventListener("click", closeFeedbackModal);
  }

  const fbBackdrop = feedbackModal
    ? feedbackModal.querySelector(".modal-backdrop")
    : null;
  if (fbBackdrop) {
    fbBackdrop.addEventListener("click", closeFeedbackModal);
  }

  if (feedbackForm) {
    feedbackForm.addEventListener("submit", handleFeedbackSubmit);
  }
});



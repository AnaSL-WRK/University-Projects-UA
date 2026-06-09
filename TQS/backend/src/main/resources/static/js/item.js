const API_BASE = "";

// pode não haver user autenticado
const CURRENT_USER_ID =
  typeof getCurrentUserId === "function" ? getCurrentUserId() : null;


// DETALHE
const container = document.getElementById("item-details");

// LIGHTBOX
const lightboxEl = document.getElementById("lightbox");
const lightboxImg = document.getElementById("lightbox-image");
const lightboxCloseBtn = lightboxEl.querySelector(".lightbox-close");
const lightboxPrevBtn = lightboxEl.querySelector(".lightbox-prev");
const lightboxNextBtn = lightboxEl.querySelector(".lightbox-next");
const lightboxBackdrop = lightboxEl.querySelector(".lightbox-backdrop");

// BOOKING / MODAL
const bookingModal = document.getElementById("booking-modal");
const modalClose = document.getElementById("modal-close");

// datas horas
const bookingForm = document.getElementById("booking-form");
const bookingMessage = document.getElementById("booking-message");
const cancelBookingButton = document.getElementById("cancel-booking-button");

const startDateInput = document.getElementById("startDate");
const endDateInput = document.getElementById("endDate");
const startTimeInput = document.getElementById("startTime");
const endTimeInput = document.getElementById("endTime");

// secções do modal
const datesSection = document.getElementById("dates-section");
const paymentSection = document.getElementById("payment-section");
const paymentSummary = document.getElementById("payment-summary");
const payButton = document.getElementById("pay-button");

// Stripe
let stripe = null;
let stripeElements = null;
let cardElement = null;
let stripeKeyLoaded = false;

// estado da galeria
let currentImages = [];
let currentIndex = 0;

// estado booking/pagamento
let lastBookingId = null;
let bookingStep = "dates"; // "dates" ou "payment"
let currentClientSecret = null;
let currentAmountCents = null;
let currentCurrency = "eur";
let currentEquipmentCache = null; // guarda o equipamento para cálculo

// flatpickr
let startPicker = null;
let endPicker = null;
let disabledRanges = [];

// ---- helpers ----
function nice(text) {
  return text
    ? text.replace(/_/g, " ").toLowerCase().replace(/(^|\s)\S/g, s =>
        s.toUpperCase()
      )
    : "";
}

function getEquipmentIdFromUrl() {
  const params = new URLSearchParams(window.location.search);
  return params.get("id");
}

async function loadStripeKey() {
  if (stripeKeyLoaded) return;

  const res = await authFetch(`${API_BASE}/payments/stripe-key`);
  if (!res.ok) {
    throw new Error("Não foi possível obter a Stripe publishable key");
  }
  const data = await res.json();

  stripe = Stripe(data.publishableKey);
  stripeElements = stripe.elements();
  stripeKeyLoaded = true;
}

// ---------- LIGHTBOX ----------

function updateLightboxImage() {
  const img = currentImages[currentIndex];
  if (!img) return;

  const src = img.imageUrl.startsWith("http")
    ? img.imageUrl
    : `${API_BASE}${img.imageUrl}`;

  lightboxImg.src = src;
}

function openLightbox(index) {
  if (!currentImages.length) return;
  currentIndex = index;
  updateLightboxImage();
  lightboxEl.classList.remove("hidden");
}

function closeLightbox() {
  lightboxEl.classList.add("hidden");
}

function showNext(delta) {
  if (!currentImages.length) return;
  currentIndex = (currentIndex + delta + currentImages.length) % currentImages.length;
  updateLightboxImage();
}

// ---------- CARREGAR EQUIPAMENTO ----------

async function loadItem() {
  const id = getEquipmentIdFromUrl();
  if (!id) {
    container.innerHTML = "<p>Equipamento não encontrado (ID em falta).</p>";
    return;
  }

  container.innerHTML = "<p>A carregar...</p>";

  try {
    const res = await fetch(`${API_BASE}/items/${encodeURIComponent(id)}`);
    if (!res.ok) {
      if (res.status === 404) {
        container.innerHTML = "<p>Equipamento não encontrado.</p>";
        return;
      }
      throw new Error("HTTP " + res.status);
    }

    const e = await res.json();
    currentEquipmentCache = e;

    const price = e.hourRate ?? e.hourlyRate ?? "-";
    const totalRentals = e.totalRentals ?? 0;

    const availabilityRaw = e.availabilityStatus || "UNAVAILABLE";
    const availabilityNice = nice(availabilityRaw);
    const conditionNice = e.condition ? nice(e.condition) : "-";
    const brand = e.brand ?? "-";
    const model = e.model ?? "-";
    const size  = e.size  ?? "-";

    // ---- LÓGICA DE ROLES PARA RESERVA ----
    const currentUser =
      typeof getCurrentUser === "function" ? getCurrentUser() : null;

    let canReserve = false;
    if (currentUser) {
      const isOwner = !!currentUser.isOwner;
      const isRenter = !!currentUser.isRenter;
      const isAdmin = !!currentUser.isAdmin;

      // se for renter OU admin → pode reservar
      if (isRenter || isAdmin) {
        canReserve = true;
      }

      // se for apenas owner (sem renter/admin) → NÃO pode reservar
      if (isOwner && !isRenter && !isAdmin) {
        canReserve = false;
      }
    }
    // se não estiver autenticado → (sem botão)

    let actionHtml = "";
    if (availabilityRaw === "AVAILABLE") {
      if (canReserve) {
        actionHtml = `
          <button type="button" class="primary-btn" id="reserve-btn">
            Reservar
          </button>
          <span class="badge badge-available">
            Disponível para reserva
          </span>
        `;
      } else {
        // disponível mas sem permissão para reservar
        actionHtml = `
          <span class="badge badge-available">
            Disponível para reserva
          </span>
        `;
      }
    } else {
      actionHtml = `
        <span class="badge badge-unavailable">
          Indisponível para reserva
        </span>
      `;
    }

    const images = Array.isArray(e.images) ? e.images : [];
    currentImages = images;

    const imagesHtml = images.length
      ? `
        <div class="item-gallery">
          ${images
            .map((img, idx) => {
              const src = img.imageUrl.startsWith("http")
                ? img.imageUrl
                : `${API_BASE}${img.imageUrl}`;
              return `
                <figure class="item-image"
                        data-index="${idx}"
                        style="background-image: url('${src}')"></figure>
              `;
            })
            .join("")}
        </div>
      `
      : `<p class="no-images">Sem imagens disponíveis.</p>`;

    container.innerHTML = `
      <div class="item-detail-card">
        <h2>${e.name}</h2>
        <p class="item-detail-category"><strong>Categoria:</strong> ${e.category}</p>
        <p><strong>Descrição:</strong> ${e.description ?? "Sem descrição."}</p>

        <div class="item-detail-meta">
          <p><strong>Preço:</strong> ${price} € / hora</p>
          <p><strong>Disponibilidade:</strong> ${availabilityNice}</p>
          <p><strong>Estado:</strong> ${conditionNice}</p>
          <p><strong>Marca:</strong> ${brand}</p>
          <p><strong>Modelo:</strong> ${model}</p>
          <p><strong>Tamanho:</strong> ${size}</p>
          <p><strong>Distrito:</strong> ${nice(e.district)}</p>
          <p><strong>Rating:</strong> ${
            e.ratingAverage != null && e.ratingCount > 0
              ? `${e.ratingAverage} / 5 (${e.ratingCount} avaliações)`
              : "Sem avaliações ainda"
          }</p>
          <p><strong>Total de alugueres:</strong> ${totalRentals}</p>
        </div>

        <div class="item-detail-actions">
          ${actionHtml}
        </div>

        <h3>Imagens</h3>
        ${imagesHtml}

        <h3>Avaliações dos utilizadores</h3>
        <div id="feedback-list" class="feedback-list">
          <p>A carregar avaliações...</p>
        </div>
      </div>
    `;

    // thumbs → lightbox
    const thumbs = container.querySelectorAll(".item-image");
    thumbs.forEach(el => {
      const idx = Number(el.getAttribute("data-index"));
      el.addEventListener("click", () => openLightbox(idx));
    });

    // botão Reservar (só existe se canReserve==true)
    const reserveBtn = document.getElementById("reserve-btn");
    if (reserveBtn && bookingModal) {
      reserveBtn.addEventListener("click", openBookingModal);
    }

    // carregar feedback / comentários
    loadFeedbackForEquipment(e.id);

  } catch (err) {
    console.error(err);
    container.innerHTML = "<p>Erro ao carregar o equipamento.</p>";
  }
}

// ---------- BOOKINGS: carregar reservas para disabledRanges ----------

async function loadBookingsForEquipment(equipmentId) {
  try {
    const res = await authFetch(`${API_BASE}/bookings?equipmentId=${equipmentId}`);
    if (!res.ok) {
      throw new Error("HTTP " + res.status);
    }
    const bookings = await res.json();

    const active = bookings.filter(
      b => b.status === "PENDING" || b.status === "CONFIRMED"
    );

    disabledRanges = active.map(b => ({
      from: b.startDate,
      to: b.endDate
    }));

    // reserva ativa deste user
    const myActive = active.find(
      b => b.renter && b.renter.id === CURRENT_USER_ID
    );
    if (myActive) {
      lastBookingId = myActive.id;
      cancelBookingButton.classList.remove("hidden");
    } else {
      lastBookingId = null;
      cancelBookingButton.classList.add("hidden");
    }

    initFlatpickr();

  } catch (err) {
    console.error("Erro a carregar bookings:", err);
    disabledRanges = [];
    initFlatpickr();
  }
}

// ---------- FLATPICKR ----------

function initFlatpickr() {
  if (startPicker) startPicker.destroy();
  if (endPicker) endPicker.destroy();

  const opts = {
    dateFormat: "Y-m-d",
    minDate: "today",
    disable: disabledRanges,
    locale: "pt",
    onChange: syncMinEndDate
  };

  startPicker = flatpickr(startDateInput, opts);
  endPicker = flatpickr(endDateInput, opts);
}

function syncMinEndDate(selectedDates) {
  if (!endPicker) return;
  if (selectedDates && selectedDates[0]) {
    endPicker.set("minDate", selectedDates[0]);
  } else {
    endPicker.set("minDate", "today");
  }
}

// ---------- FEEDBACK / COMENTÁRIOS ----------

function renderStars(rating) {
  const r = Math.round(Number(rating) || 0);
  const full = "★".repeat(Math.min(r, 5));
  const empty = "☆".repeat(Math.max(0, 5 - r));
  return full + empty;
}

async function loadFeedbackForEquipment(equipmentId) {
  const listEl = document.getElementById("feedback-list");
  if (!listEl) return;

  listEl.innerHTML = "<p>A carregar avaliações...</p>";

  try {
    const res = await fetch(`${API_BASE}/items/${encodeURIComponent(equipmentId)}/feedback`);
    if (!res.ok) {
      throw new Error("HTTP " + res.status);
    }

    const feedbacks = await res.json();

    if (!Array.isArray(feedbacks) || feedbacks.length === 0) {
      listEl.innerHTML = "<p>Este equipamento ainda não tem avaliações.</p>";
      return;
    }

    listEl.innerHTML = "";

    feedbacks.forEach(f => {
      const card = document.createElement("div");
      card.className = "feedback-card";

      const stars = renderStars(f.rating);
      const ratingText = f.rating != null ? `${f.rating}/5` : "-";
      const author = f.renterName || (f.renter && f.renter.name) || "Utilizador";
      const created = f.createdAt ? f.createdAt.substring(0, 10) : "";

      card.innerHTML = `
        <div class="feedback-header">
          <span class="feedback-stars">${stars}</span>
          <span class="feedback-rating">${ratingText}</span>
        </div>
        <p class="feedback-meta">
          <strong>${author}</strong>
          ${created ? ` · <span class="feedback-date">${created}</span>` : ""}
        </p>
        <p class="feedback-comment">
          ${f.comment ? f.comment : "<em>Sem comentário.</em>"}
        </p>
      `;

      listEl.appendChild(card);
    });

  } catch (err) {
    console.error("Erro ao carregar feedback:", err);
    listEl.innerHTML = "<p>Erro ao carregar avaliações.</p>";
  }
}

// ---------- MODAL RESERVA / PAGAMENTO ----------

function resetBookingModal() {
  bookingMessage.textContent = "";
  bookingStep = "dates";
  currentClientSecret = null;
  currentAmountCents = null;

  if (datesSection) datesSection.classList.remove("hidden");
  if (paymentSection) paymentSection.classList.add("hidden");

  if (startDateInput) startDateInput.value = "";
  if (endDateInput) endDateInput.value = "";
  if (startTimeInput) startTimeInput.value = "";
  if (endTimeInput) endTimeInput.value = "";

  if (cardElement) {
    cardElement.unmount();
    cardElement = null;
  }
}

function openBookingModal() {
  // segurança extra: só abre se estiver autenticado
  if (!CURRENT_USER_ID) {
    window.location.href = "login.html";
    return;
  }

  if (!bookingModal) return;
  resetBookingModal();
  bookingModal.classList.remove("hidden");

  const equipmentId = getEquipmentIdFromUrl();
  if (equipmentId) {
    loadBookingsForEquipment(equipmentId);
  }
}

function closeBookingModal() {
  if (!bookingModal) return;
  bookingModal.classList.add("hidden");
}

// Stripe
async function initStripeIfNeeded() {
  await loadStripeKey();

  if (!cardElement) {
    cardElement = stripeElements.create("card");
    cardElement.mount("#card-element");
  }
}

// ---- calculo de dinheiro em cents com base em horas ----
function computeAmountCents(equipment, startDateStr, endDateStr, startTimeStr, endTimeStr) {
  const hourRate = Number(equipment.hourRate ?? equipment.hourlyRate ?? 0);
  if (!hourRate) return 0;

  const startTime = startTimeStr && startTimeStr.length >= 4 ? startTimeStr : "00:00";
  const endTime = endTimeStr && endTimeStr.length >= 4 ? endTimeStr : "23:59";

  const start = new Date(`${startDateStr}T${startTime}`);
  const end = new Date(`${endDateStr}T${endTime}`);

  const diffMs = end.getTime() - start.getTime();
  const hours = diffMs / (1000 * 60 * 60);

  if (hours <= 0) return 0;

  const total = hourRate * hours;
  return Math.max(1, Math.round(total * 100));
}

// ---------- SUBMIT DO FORM (datas → pagamento) ----------

async function handleBookingFormSubmit(event) {
  event.preventDefault();

  if (!CURRENT_USER_ID) {
    bookingMessage.textContent = "Tens de iniciar sessão como renter ou admin para reservar.";
    return;
  }

  const equipmentId = getEquipmentIdFromUrl();
  if (!equipmentId) {
    bookingMessage.textContent = "Erro: ID do equipamento não encontrado.";
    return;
  }

  if (bookingStep !== "dates") {
    return;
  }

  const startDate = startDateInput.value;
  const endDate = endDateInput.value;
  const startTime = startTimeInput.value;
  const endTime = endTimeInput.value;

  if (!startDate || !endDate || !startTime || !endTime) {
    bookingMessage.textContent = "Por favor preenche datas e horas de início/fim.";
    return;
  }

  if (endDate < startDate) {
    bookingMessage.textContent =
      "A data de fim deve ser posterior ou igual à data de início.";
    return;
  }

  if (startDate === endDate && endTime <= startTime) {
    bookingMessage.textContent =
      "Na mesma data, a hora de fim deve ser posterior à de início.";
    return;
  }

  try {
    let equip = currentEquipmentCache;
    if (!equip) {
      const equipRes = await fetch(`${API_BASE}/items/${encodeURIComponent(equipmentId)}`);
      if (!equipRes.ok) throw new Error("Erro ao carregar equipamento para preço.");
      equip = await equipRes.json();
      currentEquipmentCache = equip;
    }

    const amountCents = computeAmountCents(equip, startDate, endDate, startTime, endTime);
    if (!amountCents || amountCents <= 0) {
      bookingMessage.textContent =
        "Não foi possível calcular o valor do pagamento (horas inválidas?).";
      return;
    }

    //criar booking PENDING 
    const bookingRes = await authFetch(`${API_BASE}/bookings`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        equipmentId: Number(equipmentId),
        userId: CURRENT_USER_ID,
        startDate,
        endDate
      })
    });

    if (!bookingRes.ok) {
      const txt = await bookingRes.text();
      bookingMessage.textContent = "Erro ao criar reserva: " + txt;
      return;
    }

    const booking = await bookingRes.json();
    lastBookingId = booking.id;

    //criar PaymentIntent no backend
    const payIntentRes = await authFetch(`${API_BASE}/payments/intent`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        bookingId: booking.id,
        amountCents: amountCents,
        currency: "eur"
      })
    });

    if (!payIntentRes.ok) {
      const txt = await payIntentRes.text();
      bookingMessage.textContent = "Erro ao iniciar pagamento: " + txt;
      return;
    }

    const payIntentData = await payIntentRes.json();
    currentClientSecret = payIntentData.clientSecret;
    currentAmountCents = amountCents;
    currentCurrency = "eur";

    const hours = (amountCents / 100) /
      (Number(equip.hourRate ?? equip.hourlyRate ?? 0));

    paymentSummary.textContent =
      `Vais reservar de ${startDate} ${startTime} até ${endDate} ${endTime} ` +
      `(${hours.toFixed(1)}h aprox.) por um total de ${(amountCents / 100).toFixed(2)} €.`;  

    await initStripeIfNeeded();
    if (datesSection) datesSection.classList.add("hidden");
    if (paymentSection) paymentSection.classList.remove("hidden");
    bookingStep = "payment";
    bookingMessage.textContent =
      "Reserva criada. Introduz os dados de pagamento para a confirmar.";

  } catch (err) {
    console.error(err);
    bookingMessage.textContent =
      "Ocorreu um erro ao comunicar com o servidor.";
  }
}

// ---------- PAGAMENTO (segunda fase) ----------

async function handlePayButtonClick() {
  if (bookingStep !== "payment") return;

  if (!stripe || !cardElement || !currentClientSecret || !lastBookingId) {
    bookingMessage.textContent =
      "Pagamento não inicializado corretamente.";
    return;
  }

  bookingMessage.textContent = "A processar pagamento...";

  try {
    const result = await stripe.confirmCardPayment(currentClientSecret, {
      payment_method: { card: cardElement }
    });

    if (result.error) {
      bookingMessage.textContent = "Erro no pagamento: " + result.error.message;
      return;
    }

    if (result.paymentIntent.status !== "succeeded") {
      bookingMessage.textContent =
        "Pagamento não foi concluído. Estado: " + result.paymentIntent.status;
      return;
    }

    const confirmRes = await authFetch(`${API_BASE}/payments/confirm`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        bookingId: lastBookingId,
        amountCents: currentAmountCents,
        currency: currentCurrency,
        paymentIntentId: result.paymentIntent.id
      })
    });

    if (!confirmRes.ok) {
      const txt = await confirmRes.text();
      bookingMessage.textContent = "Erro ao confirmar pagamento: " + txt;
      return;
    }

    bookingMessage.textContent =
      "Pagamento efetuado e reserva confirmada com sucesso!";

    loadItem();

    setTimeout(() => {
      closeBookingModal();
    }, 2000);
  } catch (err) {
    console.error(err);
    bookingMessage.textContent =
      "Ocorreu um erro ao comunicar com o servidor no pagamento.";
  }
}

// ---------- CANCELAR RESERVA DO USER ----------

async function handleCancelBookingClick() {
  if (!lastBookingId) {
    bookingMessage.textContent = "Não há reserva para cancelar.";
    return;
  }

  const confirmCancel = window.confirm(
    "Tens a certeza que queres cancelar esta reserva?"
  );
  if (!confirmCancel) return;

  try {
    const response = await authFetch(
      `${API_BASE}/bookings/${lastBookingId}?userId=${CURRENT_USER_ID}`,
      { method: "DELETE" }
    );

    if (!response.ok && response.status !== 204) {
      const text = await response.text();
      bookingMessage.textContent = "Erro ao cancelar reserva: " + text;
      return;
    }

    bookingMessage.textContent = "Reserva cancelada com sucesso.";
    lastBookingId = null;
    cancelBookingButton.classList.add("hidden");
    loadItem();

  } catch (err) {
    console.error(err);
    bookingMessage.textContent =
      "Ocorreu um erro ao comunicar com o servidor ao cancelar a reserva.";
  }
}

// ---------- EVENTOS GERAIS ----------

window.addEventListener("DOMContentLoaded", () => {
  initRoleBasedHeader();
  requireRoleForPage({ requireLogin: false }); // com comportamento diferente se loged in 

  loadItem();

  // lightbox
  lightboxCloseBtn.addEventListener("click", closeLightbox);
  lightboxBackdrop.addEventListener("click", closeLightbox);

  lightboxPrevBtn.addEventListener("click", () => showNext(-1));
  lightboxNextBtn.addEventListener("click", () => showNext(1));

  window.addEventListener("keydown", (e) => {
    if (lightboxEl.classList.contains("hidden")) return;
    if (e.key === "Escape") closeLightbox();
    if (e.key === "ArrowRight") showNext(1);
    if (e.key === "ArrowLeft") showNext(-1);
  });

 
  if (modalClose) {
    modalClose.addEventListener("click", closeBookingModal);
  }
  const modalBackdrop = document.querySelector("#booking-modal .modal-backdrop");
  if (modalBackdrop) {
    modalBackdrop.addEventListener("click", closeBookingModal);
  }

  // submit datas -> fase pagamento
  if (bookingForm) {
    bookingForm.addEventListener("submit", handleBookingFormSubmit);
  }

  // botão pagar (Stripe)
  if (payButton) {
    payButton.addEventListener("click", handlePayButtonClick);
  }

  // cancelar reserva
  if (cancelBookingButton) {
    cancelBookingButton.addEventListener("click", handleCancelBookingClick);
  }
});

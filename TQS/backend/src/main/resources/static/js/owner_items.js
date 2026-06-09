const API_BASE = ""; 
const CURRENT_USER_ID = getCurrentUserId();
if (!CURRENT_USER_ID) {
  window.location.href = "login.html";
}

const formEl = document.getElementById("search-form");
const inputEl = document.getElementById("search-input");
const statusEl = document.getElementById("my-status");
const resultsEl = document.getElementById("results");


let allItems = [];    // todos os itens do owner
let currentFilter = "";


function nice(text) {
  return text
    ? text.replace(/_/g, " ").toLowerCase().replace(/(^|\s)\S/g, s => s.toUpperCase())
    : "";
}

// carregar itens do backend
async function loadMyItems() {
  statusEl.textContent = "A carregar os seus equipamentos...";
  resultsEl.innerHTML = "";

  try {
    const res = await authFetch(`${API_BASE}/items/owner/${CURRENT_USER_ID}`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const data = await res.json();

    allItems = Array.isArray(data) ? data : [];
    statusEl.textContent = `Encontrados ${allItems.length} equipamentos.`;

    renderResults();
  } catch (err) {
    console.error(err);
    statusEl.textContent = "Erro ao carregar os seus equipamentos.";
    resultsEl.innerHTML = "";
  }
}

// ---------- apagar item ----------
async function deleteItem(itemId) {
  const sure = window.confirm("Tens a certeza que queres apagar este equipamento?");
  if (!sure) return;

  try {
    const res = await authFetch(`${API_BASE}/items/${itemId}`, {
      method: "DELETE"
    });

    if (!res.ok && res.status !== 204) {
      const text = await res.text();
      alert("Erro ao apagar equipamento: " + text);
      return;
    }

    // remover da lista em memória
    allItems = allItems.filter(e => e.id !== itemId);
    renderResults();
    statusEl.textContent = `Equipamento apagado com sucesso. (${allItems.length} restantes)`;

  } catch (err) {
    console.error(err);
    alert("Erro ao comunicar com o servidor ao apagar o equipamento.");
  }
}


// aplicar filtro por nome e desenhar cards
function renderResults() {
  const filter = currentFilter.trim().toLowerCase();
  resultsEl.innerHTML = "";

  let filtered = allItems;
  if (filter) {
    filtered = allItems.filter(e =>
      (e.name || "").toLowerCase().includes(filter)
    );
  }

  if (filtered.length === 0) {
    resultsEl.innerHTML = "<p>Nenhum equipamento encontrado.</p>";
    return;
  }

  filtered.forEach(e => {
    const price = e.hourRate ?? e.hourlyRate ?? "—";

    // escolhe cover 
    let coverSrc = null;
    if (Array.isArray(e.images) && e.images.length > 0) {
      const coverImg = e.images.find(img => img.cover) || e.images[0];
      if (coverImg && coverImg.imageUrl) {
        coverSrc = coverImg.imageUrl.startsWith("http")
          ? coverImg.imageUrl
          : `${API_BASE}${coverImg.imageUrl}`;
      }
    }

    const card = document.createElement("div");
    card.className = "item-card owner-item-card";

    const isActive = e.availabilityStatus === "AVAILABLE";

    card.innerHTML = `
    <div class="owner-item-main">
        ${
          coverSrc
            ? `<div class="owner-item-thumb" style="background-image:url('${coverSrc}')"></div>`
            : `<div class="owner-item-thumb owner-item-thumb--empty"></div>`
        }
      <div class="owner-item-info">
          <h3>${e.name}</h3>
          <p class="muted">${e.description ?? ""}</p>
          <p><strong>Categoria:</strong> ${e.category}</p>
          <p><strong>Preço:</strong> ${price} € / hora</p>
          <p><strong>Distrito:</strong> ${nice(e.district)}</p>
          <p><strong>Estado:</strong> ${nice(e.availabilityStatus)}</p>
        </div>
      </div>
      <div class="owner-item-actions">
        <button type="button" class="btn-secondary btn-edit">Editar</button>
        <button type="button"
                class="btn-secondary btn-toggle ${isActive ? "btn-danger" : "btn-success"}">
          ${isActive ? "Desativar" : "Ativar"}
        </button>
        <button type="button" class="btn-secondary btn-delete">Apagar</button>
      </div>
    `;

    // botão editar
    const editBtn = card.querySelector(".btn-edit");
    editBtn.addEventListener("click", () => {
      window.location.href = `owner.html?edit=${encodeURIComponent(e.id)}`;
    });

    //toggle
    const toggleBtn = card.querySelector(".btn-toggle");
    toggleBtn.addEventListener("click", () => toggleActive(e));

    // botão apagar
    const deleteBtn = card.querySelector(".btn-delete");
    deleteBtn.addEventListener("click", () => {
      deleteItem(e.id);
    });

    resultsEl.appendChild(card);
  });
}

// submit do formulário -> atualiza filtro
formEl.addEventListener("submit", (ev) => {
  ev.preventDefault();
  currentFilter = inputEl.value || "";
  renderResults();
});

// filtro "live" enquanto escreve 
inputEl.addEventListener("input", () => {
  currentFilter = inputEl.value || "";
  renderResults();
});



// ---- toggle ativo/inativo no backend ----
async function toggleActive(item) {
  const newActive = item.availabilityStatus !== "AVAILABLE";

  try {
    const res = await authFetch(
      `${API_BASE}/items/${item.id}/activate?active=${newActive}`,
      { method: "PATCH" }
    );
    if (!res.ok) throw new Error("HTTP " + res.status);

    const updated = await res.json();
    // atualizar o estado local
    item.availabilityStatus = updated.availabilityStatus;

    // re-render 
    renderResults();
  } catch (err) {
    console.error(err);
    alert("Erro ao alterar estado do equipamento.");
  }
}


// loads
window.addEventListener("DOMContentLoaded", async () => {
  //Header e proteção de acesso por role
  initRoleBasedHeader();
  requireRoleForPage({ requireLogin: true, owner: true});

  loadMyItems();
});



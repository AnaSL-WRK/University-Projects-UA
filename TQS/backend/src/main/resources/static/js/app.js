const API_BASE = "";
// pode não haver user autenticado
const CURRENT_USER_ID =
  typeof getCurrentUserId === "function" ? getCurrentUserId() : null;


// ELEMENTOS
const form = document.getElementById("search-form");
const input = document.getElementById("search-input");
const button = document.getElementById("search-button");

const districtSelect = document.getElementById("district-select");
const categorySelect = document.getElementById("category-select");

const priceRange = document.getElementById("price-range");
const priceInput = document.getElementById("price-input");
const clearPriceBtn = document.getElementById("clear-price");

const matchBtn = document.getElementById("match-btn");

const statusEl = document.getElementById("status");
const resultsEl = document.getElementById("results");
const paginationEl = document.getElementById("pagination");

// ESTADO
let matchMode = "OR";
let currentPage = 0;
let totalPages = 1;
let pageSize = 5;


// ----- HELPERS -----
function nice(text) {
  return text
    ? text.replace(/_/g, " ").toLowerCase().replace(/(^|\s)\S/g, s => s.toUpperCase())
    : "";
}

function clearResults() {
  resultsEl.innerHTML = "";
  paginationEl.innerHTML = "";
}

function renderResults(items) {
  clearResults();

  if (!items || items.length === 0) {
    resultsEl.innerHTML = "<p>Nenhum item encontrado.</p>";
    return;
  }

  items.forEach(e => {
    const price = e.hourRate ?? e.hourlyRate ?? "—";

    //cover image
    let coverImg = null;
    if (Array.isArray(e.images) && e.images.length > 0) {
      coverImg = e.images.find(img => img.cover) || e.images[0];
    }

    //build URL for the image
    let coverImgHtml = "";
    if (coverImg && coverImg.imageUrl) {
      const src = coverImg.imageUrl.startsWith("http")
        ? coverImg.imageUrl
        : `${API_BASE}${coverImg.imageUrl}`;

      coverImgHtml = `
        <div class="item-card-thumb">
          <img src="${src}" alt="${e.name}" />
        </div>
      `;
    }

    const link = document.createElement("a");
    link.href = `item.html?id=${encodeURIComponent(e.id)}`;
    link.className = "item-card-link";

    const div = document.createElement("div");
    div.className = "item-card";
    div.innerHTML = `
      ${coverImgHtml}
      <div class="item-card-body">
        <h3>${e.name}</h3>
        <p>${e.description ?? ""}</p>
        <p><strong>Categoria:</strong> ${e.category}</p>
        <p><strong>Preço:</strong> ${price} € / hora</p>
        <p><strong>Distrito:</strong> ${nice(e.district)}</p>
      </div>
    `;
    
    link.appendChild(div);
    resultsEl.appendChild(link);
  });
}

function renderPagination() {
  paginationEl.innerHTML = "";
  if (totalPages <= 1) return;

  for (let i = 0; i < totalPages; i++) {
    const btn = document.createElement("button");
    btn.className = "page-number";
    btn.textContent = (i + 1);
    if (i === currentPage) btn.classList.add("active");
    btn.onclick = () => fetchPage(i);
    paginationEl.appendChild(btn);
  }
}


// ----- CARREGAR ENUMS DO BACKEND -----

async function loadDistricts() {
  try {
    const res = await fetch(`${API_BASE}/enums/districts`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const districts = await res.json(); // array de strings

    // limpa tudo menos o placeholder
    districtSelect.innerHTML = '<option value="">Distrito</option>';

    districts.forEach(d => {
      const opt = document.createElement("option");
      opt.value = d;         
      opt.textContent = nice(d);
      districtSelect.appendChild(opt);
    });
  } catch (err) {
    console.error("Erro ao carregar distritos", err);
  }
}

async function loadCategories() {
  try {
    const res = await fetch(`${API_BASE}/enums/categories`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const categories = await res.json(); // [{code, label}, ...]

    categorySelect.innerHTML = '<option value="">Categoria</option>';

    categories.forEach(c => {
      const opt = document.createElement("option");
      opt.value = c.code;      
      opt.textContent = c.label; 
      categorySelect.appendChild(opt);
    });
  } catch (err) {
    console.error("Erro ao carregar categorias", err);
  }
}


// ----- FETCH /items COM FILTROS -----
async function fetchPage(page) {
  currentPage = page;

  let url = `${API_BASE}/items?page=${page}&size=${pageSize}&match=${matchMode}`;

  const s = input.value.trim();
  if (s) url += `&search=${encodeURIComponent(s)}`;

  if (districtSelect.value) url += `&district=${districtSelect.value}`;
  if (categorySelect.value) url += `&category=${categorySelect.value}`;

  const maxPriceVal = priceInput.value ? Number(priceInput.value) : 0;
  if (maxPriceVal > 0) url += `&maxPrice=${maxPriceVal}`;

  statusEl.textContent = "A procurar...";

  try {
    const res = await fetch(url);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const data = await res.json();

    renderResults(data.content);
    currentPage = data.page ?? 0;
    totalPages = data.totalPages ?? 1;
    renderPagination();

    statusEl.textContent = `Encontrados ${data.totalElements ?? data.content?.length ?? 0} resultados.`;
  } catch (err) {
    console.error(err);
    statusEl.textContent = "Erro ao procurar.";
    resultsEl.innerHTML = "";
    paginationEl.innerHTML = "";
  }
}


// // ------ AND / OR ------
// matchBtn.addEventListener("click", () => {
//   matchMode = matchMode === "AND" ? "OR" : "AND";
//   matchBtn.textContent = "Mode: " + matchMode;
//   fetchPage(0);
// });

// ------ SLIDER <-> NUMBER SYNC ------
function syncPriceFromRange() {
  const v = Number(priceRange.value);
  priceInput.value = v > 0 ? v : "";
}

function syncPriceFromInput() {
  let v = priceInput.value === "" ? 0 : Number(priceInput.value);
  if (Number.isNaN(v) || v < 0) v = 0;
  if (v > Number(priceRange.max)) v = Number(priceRange.max);

  priceInput.value = v > 0 ? v : "";
  priceRange.value = String(v);
}

priceRange.addEventListener("input", () => { syncPriceFromRange(); });
priceRange.addEventListener("change", () => { syncPriceFromRange(); fetchPage(0); });

priceInput.addEventListener("input", () => { syncPriceFromInput(); });
priceInput.addEventListener("change", () => { syncPriceFromInput(); fetchPage(0); });

clearPriceBtn.addEventListener("click", () => {
  priceRange.value = "0";
  priceInput.value = "";
  fetchPage(0);
});

// ------ ALTERAÇÕES DE FILTRO ------
districtSelect.addEventListener("change", () => fetchPage(0));
categorySelect.addEventListener("change", () => fetchPage(0));

// ------ SEARCH SUBMIT ------
form.addEventListener("submit", (e) => {
  e.preventDefault();
  fetchPage(0);
});

// ------ LOADING INICIAL ------
window.addEventListener("DOMContentLoaded", () => {
  initRoleBasedHeader();
  requireRoleForPage({ requireLogin: false});

  loadDistricts();
  loadCategories();
  syncPriceFromRange();
  fetchPage(0);
});

const API_BASE = ""; // mesma origem

// user autenticado
const CURRENT_USER_ID = getCurrentUserId();
if (!CURRENT_USER_ID) {
  window.location.href = "login.html";
}

const formEl = document.getElementById("new-item-form");
const statusEl = document.getElementById("new-item-status");
const imageInput = document.getElementById("image-input");
const previewListEl = document.getElementById("image-preview-list");

const districtSelect = document.getElementById("owner-district-select");
const categorySelect = document.getElementById("owner-category-select");
const conditionSelect = document.getElementById("owner-condition-select");
const availabilitySelect = document.getElementById("owner-availability-select");

const titleEl = document.getElementById("owner-form-title");
const submitBtn = document.getElementById("owner-submit-btn");

let selectedFiles = []; // { file, id }
let dragSrcIndex = null;
let existingImages = []; // imagens que já estão no servidor

// --- modo edição ---
const params = new URLSearchParams(window.location.search);
const editIdParam = params.get("edit");
let isEditMode = !!editIdParam;
let editingId = editIdParam ? Number(editIdParam) : null;

function nice(text) {
  return text
    ? text.replace(/_/g, " ").toLowerCase().replace(/(^|\s)\S/g, s =>
        s.toUpperCase()
      )
    : "";
}

// ---- load enums do backend ----
async function loadDistricts() {
  try {
    const res = await fetch(`${API_BASE}/enums/districts`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const districts = await res.json();

    districtSelect.innerHTML = '<option value="">-- Escolhe --</option>';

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
    const categories = await res.json(); // [{code,label},...]

    categorySelect.innerHTML = '<option value="">-- Escolhe --</option>';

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

async function loadConditions() {
  try {
    const res = await fetch(`${API_BASE}/enums/conditions`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const conditions = await res.json(); // [{code,label},...]

    conditionSelect.innerHTML = '<option value="">-- Escolhe --</option>';

    conditions.forEach(c => {
      const opt = document.createElement("option");
      opt.value = c.code;
      opt.textContent = c.label;
      conditionSelect.appendChild(opt);
    });
  } catch (err) {
    console.error("Erro ao carregar conditions", err);
  }
}

async function loadAvailabilities() {
  try {
    const res = await fetch(`${API_BASE}/enums/availability`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const avs = await res.json(); // [{code,label},...]

    availabilitySelect.innerHTML = '<option value="">-- Escolhe --</option>';

    avs.forEach(a => {
      const opt = document.createElement("option");
      opt.value = a.code;
      opt.textContent = a.label;
      availabilitySelect.appendChild(opt);
    });
  } catch (err) {
    console.error("Erro ao carregar availability", err);
  }
}

// ---- previews + drag/drop  ----
function renderImagePreviews() {
  previewListEl.innerHTML = "";

  // junta tudo visualmente
  const all = [
    ...existingImages.map(img => ({
      type: "existing",
      id: img.id,
      url: img.url,
      cover: img.cover
    })),
    ...selectedFiles.map(item => ({
      type: "new",
      id: item.id,
      url: URL.createObjectURL(item.file),
      file: item.file
    }))
  ];

  if (all.length === 0) return;

  all.forEach((item, index) => {
    const div = document.createElement("div");
    div.className = "image-preview-item";
    if (index === 0) div.classList.add("cover");
    div.style.backgroundImage = `url("${item.url}")`;
    div.draggable = true;
    div.dataset.index = index;

    const label = document.createElement("div");
    label.className = "image-preview-label";
    label.textContent = index === 0 ? "Capa" : `Imagem ${index + 1}`;

    const removeBtn = document.createElement("button");
    removeBtn.type = "button";
    removeBtn.className = "image-preview-remove";
    removeBtn.textContent = "×";
    removeBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      if (item.type === "existing") {
        deleteExistingImage(editingId, item.id);
        existingImages = existingImages.filter(i => i.id !== item.id);
      } else {
        selectedFiles = selectedFiles.filter(f => f.id !== item.id);
      }
      renderImagePreviews();
    });

    // drag events
    div.addEventListener("dragstart", (e) => {
      dragSrcIndex = index;
      div.classList.add("dragging");
      e.dataTransfer.effectAllowed = "move";
    });

    div.addEventListener("dragend", () => {
      dragSrcIndex = null;
      div.classList.remove("dragging");
    });

    div.addEventListener("dragover", (e) => {
      e.preventDefault();
      e.dataTransfer.dropEffect = "move";
    });

    div.addEventListener("drop", (e) => {
      e.preventDefault();
      const targetIndex = Number(div.dataset.index);
      if (dragSrcIndex === null || dragSrcIndex === targetIndex) return;

      // reconstrói lista completa
      const combined = [
        ...existingImages.map(i => ({ ...i, type: "existing" })),
        ...selectedFiles.map(f => ({ ...f, type: "new" }))
      ];

      // reordenar
      const [moved] = combined.splice(dragSrcIndex, 1);
      combined.splice(targetIndex, 0, moved);

      existingImages = combined
        .filter(c => c.type === "existing")
        .map(({ id, url, cover }) => ({ id, url, cover }));

      selectedFiles = combined
        .filter(c => c.type === "new")
        .map(({ id, file }) => ({ id, file }));

      renderImagePreviews();
    });

    div.appendChild(removeBtn);
    div.appendChild(label);
    previewListEl.appendChild(div);
  });
}

function handleFilesSelected(event) {
  const files = Array.from(event.target.files || []);
  if (!files.length) return;

  files.forEach(file => {
    selectedFiles.push({
      file,
      id: `${Date.now()}-${Math.random()}`
    });
  });

  renderImagePreviews();
  imageInput.value = "";
}

imageInput.addEventListener("change", handleFilesSelected);

async function deleteExistingImage(itemId, imageId) {
  try {
    const res = await authFetch(`${API_BASE}/items/${itemId}/images/${imageId}`, {
      method: "DELETE"
    });
    if (!res.ok) throw new Error("HTTP " + res.status);
  } catch (err) {
    console.error("Erro ao apagar imagem", err);
  }
}

// ---- criar item ----
async function createItem(payload) {
  const res = await authFetch(`${API_BASE}/items`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify(payload)
  });

  if (!res.ok) {
    const msg = `Erro a criar equipamento (HTTP ${res.status})`;
    throw new Error(msg);
  }

  return await res.json();
}

// ---- atualizar item ----
async function updateItem(id, payload) {
  const res = await authFetch(`${API_BASE}/items/${id}`, {
    method: "PUT",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify(payload)
  });

  if (!res.ok) {
    const msg = `Erro a atualizar equipamento (HTTP ${res.status})`;
    throw new Error(msg);
  }

  return await res.json();
}

// ---- upload de uma imagem ----
async function uploadImage(equipmentId, file, cover = false) {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("cover", String(cover));

  const res = await authFetch(`${API_BASE}/items/${equipmentId}/images`, {
    method: "POST",
    body: formData
  });

  if (!res.ok) {
    throw new Error(`Erro no upload da imagem (HTTP ${res.status})`);
  }

  return await res.json();
}

// ---- carregar dados do item para edição ----
async function loadItemForEdit(id) {
  try {
    statusEl.textContent = "A carregar equipamento para edição...";

    const res = await authFetch(`${API_BASE}/items/${id}`);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const e = await res.json();

    // preenche form
    formEl.elements["name"].value = e.name ?? "";
    formEl.elements["description"].value = e.description ?? "";
    formEl.elements["hourRate"].value = e.hourRate ?? "";
    formEl.elements["brand"].value = e.brand ?? "";
    formEl.elements["model"].value = e.model ?? "";
    formEl.elements["size"].value = e.size ?? "";


    const ownerIdInput = formEl.elements["ownerId"];
    if (ownerIdInput) {
      ownerIdInput.value = e.ownerId ?? CURRENT_USER_ID ?? "";
    }

    if (e.category) categorySelect.value = e.category;
    if (e.district) districtSelect.value = e.district;
    if (e.condition) conditionSelect.value = e.condition;
    if (e.availabilityStatus) availabilitySelect.value = e.availabilityStatus;

    // mostrar imagens existentes
    if (Array.isArray(e.images) && e.images.length > 0) {
      existingImages = e.images.map(img => ({
        id: img.id,
        url: img.imageUrl.startsWith("http")
          ? img.imageUrl
          : `${API_BASE}${img.imageUrl}`,
        cover: img.cover
      }));
      renderImagePreviews();
    }

    titleEl.textContent = `Editar equipamento #${id}`;
    submitBtn.textContent = "Guardar alterações";
    statusEl.textContent = "";
  } catch (err) {
    console.error(err);
    statusEl.textContent = "Erro ao carregar equipamento para edição.";
  }
}

// ---- submit do formulário ----
formEl.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  statusEl.textContent = isEditMode ? "A guardar alterações..." : "A criar equipamento...";
  statusEl.classList.remove("status--error");

  const formData = new FormData(formEl);

  const name = (formData.get("name") || "").trim();
  const description = (formData.get("description") || "").trim();
  const category = formData.get("category") || null;
  const hourRate = Number(formData.get("hourRate"));
  const district = formData.get("district") || null;
  const brand = (formData.get("brand") || "").trim();
  const model = (formData.get("model") || "").trim();
  const size = (formData.get("size") || "").trim();
  const condition = formData.get("condition") || null;
  const availabilityStatus = formData.get("availabilityStatus") || null;


  const ownerId = CURRENT_USER_ID;

  const payload = {
    name,
    description,
    category,
    hourRate,
    district,
    brand,
    model,
    size,
    condition,
    availabilityStatus,
    ownerId
  };

  try {
    let saved;

    if (isEditMode && editingId) {
      saved = await updateItem(editingId, payload);
      statusEl.textContent = `Equipamento #${saved.id} atualizado com sucesso.`;
    } else {
      saved = await createItem(payload);
      statusEl.textContent = `Equipamento criado com ID ${saved.id}.`;
    }

    // upload de imagens novas
    if (selectedFiles.length > 0) {
      statusEl.textContent += " A enviar imagens...";

      for (let i = 0; i < selectedFiles.length; i++) {
        const { file } = selectedFiles[i];
        const cover = (i === 0);
        await uploadImage(saved.id, file, cover);
      }

      statusEl.textContent += " Imagens carregadas com sucesso.";
    }

    // ordem das imagens
    const orderedIds = existingImages.map(img => img.id);
    if (orderedIds.length > 0) {
      await authFetch(`${API_BASE}/items/${saved.id}/images/order`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(orderedIds)
      });
      statusEl.textContent += " Ordem das imagens guardada.";
    }

    if (!isEditMode) {
      // limpar apenas se for criação
      formEl.reset();
      selectedFiles = [];
      renderImagePreviews();
      districtSelect.value = "";
      categorySelect.value = "";
      conditionSelect.value = "";
      availabilitySelect.value = "";
    }

  } catch (err) {
    console.error(err);
    statusEl.textContent = err.message || "Erro ao guardar equipamento.";
    statusEl.classList.add("status--error");
  }
});

// loads
window.addEventListener("DOMContentLoaded", async () => {
  // Header e proteção de acesso por role
  initRoleBasedHeader();
  requireRoleForPage({ requireLogin: true, owner: true });

  // Carregar enums do backend
  await Promise.all([
    loadDistricts(),
    loadCategories(),
    loadConditions(),
    loadAvailabilities()
  ]);

  // Se estiver em modo edição, carrega o equipamento
  if (isEditMode && editingId) {
    await loadItemForEdit(editingId);
  }
});

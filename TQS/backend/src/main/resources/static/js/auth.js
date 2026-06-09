const TOKEN_KEY = "authToken";
const USER_KEY = "currentUser";

// --- storage helpers ---
function getAuthToken() {
  return localStorage.getItem(TOKEN_KEY);
}

function setAuthToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
}

function clearAuth() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

function parseJwt(token) {
  try {
    const payload = token.split(".")[1];
    const b64 = payload.replace(/-/g, "+").replace(/_/g, "/");
    const json = decodeURIComponent(
      atob(b64).split("").map(c => "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2)).join("")
    );
    return JSON.parse(json);
  } catch {
    return null;
  }
}

function hydrateCurrentUserFromToken() {
  const token = getAuthToken();
  if (!token) return null;

  const claims = parseJwt(token);
  if (!claims) return null;

  const userInfo = {
    id: claims.sub ? Number(claims.sub) : null,
    name: claims.name ?? null,
    email: claims.email ?? null,
    isOwner: !!claims.isOwner,
    isRenter: !!claims.isRenter,
    isAdmin: !!claims.isAdmin
  };

  if (userInfo.id) {
    localStorage.setItem(USER_KEY, JSON.stringify(userInfo));
    return userInfo;
  }
  return null;
}


function getCurrentUser() {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) return hydrateCurrentUserFromToken();

  try {
    const u = JSON.parse(raw);
    if (u && u.id) return u;
    return hydrateCurrentUserFromToken();
  } catch {
    return hydrateCurrentUserFromToken();
  }
}


function getCurrentUserId() {
  const u = getCurrentUser();
  return u?.id ?? null;
}

// --- core ---
async function authFetch(input, init = {}) {
  const token = getAuthToken();

  // clone headers (case: init.headers pode ser Headers, object, etc.)
  const headers = new Headers(init.headers || {});

  // se houver token, envia Authorization
  if (token) headers.set("Authorization", `Bearer ${token}`);


  const bodyIsFormData = (typeof FormData !== "undefined") && (init.body instanceof FormData);
  if (bodyIsFormData) {
    headers.delete("Content-Type");
  }

  const res = await fetch(input, { ...init, headers });

  // se token inválido/expirou -> logout + redirect
  if (res.status === 401) {
    clearAuth();
    // evita loop se já estiveres no login
    if (!window.location.pathname.endsWith("login.html")) {
      window.location.href = "login.html";
    }
  }

  return res;
}



function isLoggedIn() {
  return !!localStorage.getItem(TOKEN_KEY);
}

function hasOwnerRole(user) {
  return !!(user && (user.isOwner));
}

function hasRenterRole(user) {
  return !!(user && (user.isRenter));
}

function hasAdminRole(user) {
  return !!(user && user.isAdmin);
}

function hasOwnerAndRenterRole(user) {
  return hasOwnerRole(user) && hasRenterRole(user);
}

// ----- HTML dos navs por role -----

const OWNER_NAV_HTML = `
  <nav class="owner-nav">
    <a href="index.html" class="owner-nav-link">Pesquisar Equipamento</a>
    <a href="owner.html" class="owner-nav-link">Criar equipamento</a>
    <a href="owner_items.html" class="owner-nav-link">Os meus equipamentos</a>
    <a href="owner_bookings.html" class="owner-nav-link">Pedidos de reserva</a>
  </nav>
`;

const RENTER_NAV_HTML = `
  <nav class="owner-nav">
    <a href="index.html" class="owner-nav-link">Pesquisar Equipamento</a>
    <a href="my_bookings.html" class="owner-nav-link">As Minhas Reservas</a>
  </nav>
`;

const ADMIN_EXTRA_NAV_HTML = `
  <nav class="owner-nav">
    <a href="index.html" class="owner-nav-link">Pesquisar Equipamento</a>
    <a href="admin.html" class="owner-nav-link">Dashboard do Admin</a>
  </nav>
`;


const OWNER_RENTER_NAV_HTML = `
  <nav class="owner-nav">
    <a href="index.html" class="owner-nav-link">Pesquisar Equipamento</a>
    <a href="my_bookings.html" class="owner-nav-link">As Minhas Reservas</a>
    <a href="owner.html" class="owner-nav-link">Criar equipamento</a>
    <a href="owner_items.html" class="owner-nav-link">Os meus equipamentos</a>
    <a href="owner_bookings.html" class="owner-nav-link">Pedidos de reserva</a>
  </nav>
`;

// ----- Desenhar header/nav consoante roles -----

function buildRoleNavHtml(user) {
  if (!user) return ""; // sem login => sem navs de roles

  let html = "";

  if (hasOwnerAndRenterRole(user)) {
    html += OWNER_RENTER_NAV_HTML;
  } else if (hasOwnerRole(user)) {
    html += OWNER_NAV_HTML;
  } else if (hasRenterRole(user)) {
    html += RENTER_NAV_HTML;
  } else if (hasAdminRole(user)) {
    html += ADMIN_EXTRA_NAV_HTML;
  }
  return html;
}

function buildAuthLinksHtml(user) {
  if (!user) {
    // não autenticado
    return `
      <div class="auth-links">
        <a href="login.html" class="owner-nav-link">Login</a>
        <a href="register.html" class="owner-nav-link">Registo</a>
      </div>
    `;
  }

  // autenticado
  const name = user.name || user.email || "Utilizador";
  return `
    <div class="auth-links">
      <span class="auth-user">Olá, ${name}</span>
      <button type="button" id="logout-btn" class="owner-nav-link logout-link">
        Sair
      </button>
    </div>
  `;
}

function initRoleBasedHeader() {
  const user = getCurrentUser();

  const navContainer  = document.getElementById("role-nav-container");
  const authContainer = document.getElementById("auth-links-container");

  if (navContainer) {
    navContainer.innerHTML = buildRoleNavHtml(user);
  }

  if (authContainer) {
    authContainer.innerHTML = buildAuthLinksHtml(user);
  }

  // listener do logout
  const logoutBtn = document.getElementById("logout-btn");
  if (logoutBtn) {
    logoutBtn.addEventListener("click", () => {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      window.location.href = "login.html";
    });
  }
}

// ----- Proteção de páginas por role -----

/**
 * options: { requireLogin?, owner?, renter?, admin? }
 */
function requireRoleForPage(options) {
  const { requireLogin, owner, renter, admin } = options || {};

  const user = getCurrentUser();

  if (requireLogin && !user) {
    // não autenticado
    window.location.href = "login.html";
    return;
  }

  // se não se pede nenhum role específico, já está
  if (!owner && !renter && !admin) return;

  let ok = true;

  if (owner && !hasOwnerRole(user)) {
    ok = false;
  }
  if (renter && !hasRenterRole(user)) {
    ok = false;
  }
  if (admin && !hasAdminRole(user)) {
    ok = false;
  }
 

  if (!ok) {
    // sem permissões => redireciona para homepage
    window.location.href = "index.html";
  }
}

// expor globalmente
window.getCurrentUser     = getCurrentUser;
window.getCurrentUserId = getCurrentUserId;
window.isLoggedIn         = isLoggedIn;
window.initRoleBasedHeader = initRoleBasedHeader;
window.requireRoleForPage  = requireRoleForPage;


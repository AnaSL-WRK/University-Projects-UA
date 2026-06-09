(function () {
  const API_BASE = window.API_BASE || "";

  function shouldShowNotifications() {
    const u = (typeof getCurrentUser === "function") ? getCurrentUser() : null;
    return !!(u && (u.isOwner || u.isRenter) && !u.isAdmin);
  }

  function formatNiceDate(isoString) {
    if (!isoString) return "";
    const d = new Date(isoString);
    if (Number.isNaN(d.getTime())) return "";
    return d.toLocaleString("pt-PT", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit"
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    const wrapper = document.getElementById("notif-wrapper");
    const bell = document.getElementById("notif-bell");
    const dropdown = document.getElementById("notif-dropdown");
    const countEl = document.getElementById("notif-count");
    const listEl = document.getElementById("notif-list");
    const markAllBtn = document.getElementById("notif-mark-all");

    // Se a página não tiver a UI de notificações, sai silenciosamente
    if (!bell || !dropdown || !countEl || !listEl) return;

    // Só owner/renter (admin ou sem login -> não mostra / não inicializa)
    if (!shouldShowNotifications()) {
      if (wrapper) wrapper.classList.add("hidden");
      return;
    }

    if (wrapper) wrapper.classList.remove("hidden");

    const CURRENT_USER_ID =
      typeof getCurrentUserId === "function" ? getCurrentUserId() : null;

    if (!CURRENT_USER_ID) {
      if (wrapper) wrapper.classList.add("hidden");
      return;
    }

    let notifications = [];
    let isOpen = false;

    function updateBadge() {
      const unreadCount = notifications.filter(n => !n.read).length;
      if (unreadCount > 0) {
        countEl.textContent = unreadCount > 99 ? "99+" : String(unreadCount);
        countEl.classList.remove("hidden");
      } else {
        countEl.classList.add("hidden");
      }
    }

    function renderList() {
      listEl.innerHTML = "";

      if (!notifications.length) {
        listEl.innerHTML = `<div class="notif-empty">Sem notificações.</div>`;
        return;
      }

      notifications.forEach(n => {
        const item = document.createElement("div");
        item.className = "notif-item" + (n.read ? "" : " notif-item--unread");

        const title = document.createElement("div");
        title.className = "notif-item-title";
        title.textContent = n.title || "Notificação";

        const msg = document.createElement("p");
        msg.className = "notif-item-message";
        msg.textContent = n.message || "";

        const meta = document.createElement("div");
        meta.className = "notif-item-meta";
        meta.textContent = formatNiceDate(n.createdAt);

        item.appendChild(title);
        item.appendChild(msg);
        item.appendChild(meta);

        listEl.appendChild(item);
      });
    }

    async function loadNotifications() {
      try {
        const url = `${API_BASE}/users/${CURRENT_USER_ID}/notifications`;

        // usa authFetch para enviar token (e tratar 401)
        const res =
          typeof authFetch === "function" ? await authFetch(url) : await fetch(url);

        if (!res.ok) throw new Error("HTTP " + res.status);
        const data = await res.json();

        notifications = Array.isArray(data) ? data : [];

        // ordenar mais recentes primeiro
        notifications.sort((a, b) =>
          (b.createdAt || "").localeCompare(a.createdAt || "")
        );

        renderList();
        updateBadge();
      } catch (err) {
        console.error("Erro ao carregar notificações:", err);
        listEl.innerHTML = `<div class="notif-empty">Erro ao carregar notificações.</div>`;
        countEl.classList.add("hidden");
      }
    }

    function openDropdown() {
      if (isOpen) return;
      dropdown.classList.remove("hidden");
      isOpen = true;
    }

    function closeDropdown() {
      if (!isOpen) return;
      dropdown.classList.add("hidden");
      isOpen = false;
    }

    function toggleDropdown() {
      if (isOpen) closeDropdown();
      else openDropdown();
    }

    function markAllAsReadLocal() {
      notifications = notifications.map(n => ({ ...n, read: true }));
      renderList();
      updateBadge();
    }

    // Eventos
    bell.addEventListener("click", (e) => {
      e.stopPropagation();
      toggleDropdown();
    });

    document.addEventListener("click", (e) => {
      if (!isOpen) return;
      if (!dropdown.contains(e.target) && e.target !== bell) {
        closeDropdown();
      }
    });

    if (markAllBtn) {
      markAllBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        markAllAsReadLocal();
      });
    }

    // Carrega logo ao entrar na página
    loadNotifications();
  });
})();

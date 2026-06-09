const API_BASE = "";

const loginForm = document.getElementById("login-form");
const loginMessageEl = document.getElementById("login-message");

function parseJwt(token) {
  try {
    const base64Url = token.split(".")[1];
    const base64 = base64Url.replace(/-/g, "+").replace(/_/g, "/");
    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split("")
        .map(c => "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2))
        .join("")
    );
    return JSON.parse(jsonPayload);
  } catch (e) {
    console.error("Erro a decodificar JWT:", e);
    return null;
  }
}

function saveAuthData(authResponse) {
  // authResponse: { token, id, name, email, owner, renter, admin }

  localStorage.setItem("authToken", authResponse.token);

  const userInfo = {
    id: authResponse.id,
    name: authResponse.name,
    email: authResponse.email,
    isOwner: !!authResponse.owner,
    isRenter: !!authResponse.renter,
    isAdmin: !!authResponse.admin
  };

  localStorage.setItem("currentUser", JSON.stringify(userInfo));
}

async function handleLoginSubmit(ev) {
  ev.preventDefault();
  loginMessageEl.textContent = "";

  const email = document.getElementById("login-email").value.trim();
  const password = document.getElementById("login-password").value;

  if (!email || !password) {
    loginMessageEl.textContent = "Por favor preenche email e password.";
    return;
  }

  try {
    const res = await fetch(`${API_BASE}/auth/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password })
    });

    if (!res.ok) {
      const txt = await res.text();
      console.error("Erro login:", txt);
      loginMessageEl.textContent = "Credenciais inválidas ou erro no servidor.";
      return;
    }

    const data = await res.json();
    saveAuthData(data);

    loginMessageEl.textContent = "Login efetuado com sucesso! A redirecionar...";

    // redirecionar para a homepage / dashboard
    setTimeout(() => {
      window.location.href = "index.html";
    }, 1000);

  } catch (err) {
    console.error("Erro inesperado no login:", err);
    loginMessageEl.textContent = "Ocorreu um erro ao comunicar com o servidor.";
  }
}

window.addEventListener("DOMContentLoaded", () => {
  if (loginForm) {
    loginForm.addEventListener("submit", handleLoginSubmit);
  }
});

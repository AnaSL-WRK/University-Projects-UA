const API_BASE = ""; 

const registerForm = document.getElementById("register-form");
const registerMessageEl = document.getElementById("register-message");

function saveAuthDataRegister(authResponse) {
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

async function handleRegisterSubmit(ev) {
  ev.preventDefault();
  registerMessageEl.textContent = "";

  const name = document.getElementById("reg-name").value.trim();
  const email = document.getElementById("reg-email").value.trim();
  const password = document.getElementById("reg-password").value;
  const password2 = document.getElementById("reg-password2").value;
  const owner = document.getElementById("reg-owner").checked;
  const renter = document.getElementById("reg-renter").checked;

  if (!name || !email || !password || !password2) {
    registerMessageEl.textContent = "Por favor preenche todos os campos.";
    return;
  }

  if (password !== password2) {
    registerMessageEl.textContent = "As passwords não coincidem.";
    return;
  }

  if (!owner && !renter) {
    registerMessageEl.textContent =
      "Escolhe pelo menos um tipo de utilizador (Owner e/ou Renter).";
    return;
  }

  try {
    const res = await fetch(`${API_BASE}/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        name,
        email,
        password,
        owner,
        renter,
        admin: false 
      })
    });

    if (!res.ok) {
      const txt = await res.text();
      console.error("Erro registo:", txt);
      if (res.status === 409) {
        registerMessageEl.textContent = "Já existe uma conta com este email.";
      } else {
        registerMessageEl.textContent =
          "Erro ao criar conta. Verifica os dados ou tenta mais tarde.";
      }
      return;
    }

    const data = await res.json();
    saveAuthDataRegister(data);

    registerMessageEl.textContent =
      "Conta criada com sucesso! A redirecionar...";

    setTimeout(() => {
      window.location.href = "index.html";
    }, 1000);

  } catch (err) {
    console.error("Erro inesperado no registo:", err);
    registerMessageEl.textContent =
      "Ocorreu um erro ao comunicar com o servidor.";
  }
}

window.addEventListener("DOMContentLoaded", () => {
  if (registerForm) {
    registerForm.addEventListener("submit", handleRegisterSubmit);
  }
});

# Backlog Management System Setup

## 1. Overview
Configuração do backlog em Jira conforme PR1–PR5 das guidelines TQS.  
Baseado nos **10 personas oficiais**, cobrindo necessidades de renters, owners, híbridos, gestores e administrador.  
---

## 2. Épicos
- **EP-CAT** – Item Discovery & Catalog
- **EP-BKG** – Booking & Scheduling
- **EP-USR** – User Management (inclui perfis híbridos)
- **EP-OWN** – Owner Tools
- **EP-OPS** – Admin & Platform Operations

---

## 3. User Stories (MVP)

### CAT-1 — Search Items
Para Tomás, Tiago e Sofia.  
"Como Renter, quero pesquisar equipamento filtrando por categoria, distrito, preço e proximidade."

### CAT-2 — View Item Details
"Como Renter, quero ver detalhes e disponibilidade para poder decidir o aluguer."

### BKG-1 — Create Booking
"Como Renter (Manuel, Sofia), quero reservar um item entre duas datas sem conflitos."

### BKG-2 — Approve/Reject Booking
"Como Owner (Marcelo, Alice, Ricardo, Bruno), quero aprovar ou rejeitar pedidos de reserva."

### USR-1 — Register/Login (User Roles)
"Como utilizador (Joana), quero registar-me e iniciar sessão podendo ser Owner e Renter."

### OPS-1 — Admin Dashboard
"Como Administrador, quero ver métricas chave (itens ativos, reservas, volumetria)."

---

## 4. Critérios de Aceitação (Gherkin)
Given que estou autenticado
When submeto um pedido de reserva válido
Then a reserva é criada com estado PENDING


---

## 5. Workflow
To Do → In Progress → In Review → Done

---

## 6. Integração com GitHub
- Branch naming: `feature/<issue-key>-short-description`
- PR obrigatório com CI verde e QG Sonar aprovado  

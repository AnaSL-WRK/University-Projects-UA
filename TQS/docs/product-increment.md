# Iteration I2 – Product Increment Report

## 1. Introdução
Este documento descreve o incremento do produto desenvolvido na Iteração I2, conforme a definição das guidelines TQS. A implementação desta iteração cobre funcionalidades essenciais do MVP, relacionadas com pesquisa de equipamento e fluxo de reservas.  
:contentReference[oaicite:0]{index=0}

## 2. User Stories Implementadas no Incremento

### 2.1 CAT-1 — Pesquisa de Equipamento
**Descrição:**  
Como Renter (Tomás, Tiago, Sofia), quero pesquisar equipamento filtrando por categoria, distrito, preço e proximidade para encontrar rapidamente o item ideal.  
**Implementação:**  
- Endpoint `GET /api/equipment` com filtros opcionais:  
  - `category`, `district`, `priceMin`, `priceMax`, `text`  
- Suporte a paginação (`page`, `size`)  
- Camada de serviço com validação e fallback seguro  
- Testes unitários e de integração (RestAssured)

### 2.2 CAT-2 — Detalhe do Equipamento
**Descrição:**  
Como Renter, quero ver detalhes completos do equipamento, incluindo imagens, preço/dia e disponibilidade.  
**Implementação:**  
- Endpoint `GET /api/equipment/{id}`  
- Validação de erros (`404 NOT_FOUND`)  
- Secção de disponibilidade calculada a partir das reservas existentes  
- Testes unitários e integração (Testcontainers)

### 2.3 BKG-1 — Criação de Reserva
**Descrição:**  
Como Renter, quero reservar equipamento entre duas datas sem conflitos.  
**Implementação:**  
- Endpoint `POST /api/bookings`  
- Regra central: **detetar overlaps**  
- Nova reserva criada com estado **PENDING**  
- Testes de serviço para verificação de conflitos  
- Testes de API com dados reais em PostgreSQL

### 2.4 BKG-2 — Aprovação de Reserva (parcial)
**Descrição:**  
Como Owner (Marcelo, Alice, Ricardo), quero aprovar pedidos pendentes.  
**Implementação incluída nesta iteração:**  
- Endpoint `PATCH /api/bookings/{id}/confirm`  
- Verificação de papel OWNER  
- Mudança de estado para `CONFIRMED`  
- Testes unitários e de API

---

## 3. Valor Entregue
O incremento permite que:

- Renters pesquisem e reservem itens reais.  
- Owners aprovem reservas.  
- Administradores monitorizem a atividade via Actuator.  

Esta é a primeira versão funcional integrada do fluxo de negócio central.

---

## 4. Estado da Arquitetura & Qualidade
- Cobertura de testes > **65%**  
- SonarCloud sem issues bloqueantes  
- CI pipeline estável e executada em todos os PRs  

---

## 5. Próximos Passos (para I3)
- Completar o fluxo de cancelamento de reservas  
- Adicionar testes de performance (k6)  
- Iniciar o pipeline de CD (staging environment)

# System Architecture

## 1. Introdução
Este documento descreve a arquitetura inicial proposta para a plataforma de aluguer de equipamento desportivo. A solução segue um monólito modular em Spring Boot (Java 21), alinhado com as guidelines TQS para o MVP e evolução por iterações.

## 2. Estilo Arquitetural
- **Frontend Web**: React/Vite (ou HTML/JS no protótipo), consumindo a API via HTTPS/JSON.
- **Backend (Spring Boot)**: monólito modular com camadas e módulos funcionais.
- **Persistência**: JPA/Hibernate; H2 (dev/test) e PostgreSQL (staging/prod).
- **Segurança**: Spring Security + JWT, RBAC (RENTER, OWNER, ADMIN).
- **Operacional**: Spring Actuator (health/metrics), Micrometer (extensível).
- **Empacotamento**: Docker multi-stage para execução containerizada.

## 3. Módulos (MVP)
- **catalog**: gestão/listagem de itens, filtros (categoria, distrito, preço), detalhe.
- **booking**: criação/gestão de reservas, validação de overlaps, estados (PENDING, CONFIRMED, CANCELLED).
- **user**: registo, autenticação, perfis e papéis (inclui perfis híbridos).
- **ops**: endpoints técnicos (health), backoffice básico (métricas de utilização).

## 4. Modelo de Dados (alto nível)
- **User** (id, name, email, passwordHash, roles)
- **Equipment** (id, title, description, category, district, pricePerDay, images[], ownerId, status)
- **Booking** (id, equipmentId, renterId, startDate, endDate, status)

## 5. Justificação baseada em Personas
A arquitetura suporta requisitos derivados dos **10 personas oficiais**: discovery rápido (Tomás, Tiago, Sofia), gestão de grandes volumes (Bruno), papéis híbridos (Joana), controlo e confiança para owners premium (Alice), e operação/monitorização para o Administrador.

## 6. Princípios de API
- Versionamento (`/api/v1/*`)
- Contratos JSON consistentes e códigos de erro padronizados
- Regras de validação e mensagens claras

## 7. Evolução por Iterações
- **I1**: arquitetura inicial (este documento), API mínima, CI inicial  
- **I2–I3**: API completa, QA manual, CD, observabilidade  
- **I4–I5**: dados representativos, testes não-funcionais, MVP estável e deploy

[![Backend CI](https://github.com/GimmeSport/ProjetoTQS2025-2056/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/GimmeSport/ProjetoTQS2025-2056/actions/workflows/ci.yml)

# GimmeSport – Sport Equipment Renting Platform

## a) Project abstract

**GimmeSport** é uma plataforma web para aluguer de equipamento desportivo entre particulares e pequenos clubes.

O objetivo é permitir que os **renters** encontrem rapidamente o equipamento ideal (por categoria, distrito ou preço) e que **owners** consigam publicar, gerir e aprovar reservas dos seus itens. O projeto segue as guidelines de TQS, com foco em qualidade, rastreabilidade de requisitos, testes automatizados e integração contínua.

Funcionalidades principais do MVP:

- Pesquisa e filtragem de equipamento (categoria, distrito, preço máximo).
- Detalhe de equipamento com imagens, estado, disponibilidade e histórico de alugueres.
- Criação de reservas sem overlap de datas/horas.
- Gestão de reservas por parte do owner (aprovar / rejeitar / cancelar).
- Pagamentos via Stripe (sandbox) com confirmação de reserva apenas após pagamento bem sucedido.
- Notificações para owners e renters (novas reservas, cancelamentos, alterações de estado).
- API REST documentada, com pipeline CI + análise de qualidade.

## b) Project team

- **Ana Loureiro** – Team  Coordinator, DevOps Master, Developer
- **Nuno Faria** – Product Owner, QA Engineer Developer
- **Christian Fernandes** – Developer


## c) Project bookmarks

### Repositórios

- [**Main repo (backend + frontend)**](https://github.com/GimmeSport/ProjetoTQS2025-2056):  

### Backlog & Test Management

- [**Jira Backlog (épicos, user stories, tarefas)**](https://projecttqs2526g31.atlassian.net/jira/software/projects/SCRUM/summary?atlOrigin=eyJpIjoiOTVjNjg3MWIwOGVlNDFhZTgzOTk1MmMzZTljYjU0M2YiLCJwIjoiaiJ9)


### API Documentation

- **Swagger / OpenAPI UI**: `http://localhost:8080/swagger-ui.html`   
- **Documentação de Arquitetura da API**: ver `docs/Project-Specification.pdf`.   

### CI/CD & Quality

- **CI Pipeline (GitHub Actions)**  
  - Ficheiro YAML: `.github/workflows/ci.yml`   
  - Página de ações: [`[GitHub Actions]`](https://github.com/GimmeSport/ProjetoTQS2025-2056/actions)

- **SonarCloud**   
[![Quality gate](https://sonarcloud.io/api/project_badges/quality_gate?project=GimmeSport_ProjetoTQS2025-2056&token=525754afb0644e6e00e6061c5878af8139681018)](https://sonarcloud.io/summary/new_code?id=GimmeSport_ProjetoTQS2025-2056)

- **Quality Gate & Merge Request Policy**:  
  Detalhada em `docs/CI-QG-MR-Policy.pdf`.   

### Documentação em PDF (pasta `docs/`)

Principais documentos (versões PDF):

- `docs/Project-Specification.pdf` – especificação do produto (requisitos e escopo do MVP).   
- `docs/QA-Manual.pdf` – SQA tools & practices (estratégia de testes, gestão ágil, qualidade de código, DevOps).   
- `docs/System-Architecture.pdf` – arquitetura do sistema (módulos, estilo arquitetural, modelo de dados).   
- `docs/Requirements-Tests-Traceability.pdf` – matriz de rastreabilidade requisitos × testes.   
- `docs/CI-Pipeline.pdf` – pipeline de CI detalhada.   
- `docs/CI-QG-MR-Policy.pdf` – política de Quality Gate e regras de merge.   
- `docs/Backlog-Setup.pdf` – estrutura de épicos e user stories no Jira.   
- `docs/Product-Increment-I2.pdf` – relatório do incremento da iteração I2.   
- `docs/Presentation.pdf` – slides da apresentação final (export em PDF).

## Como correr o projeto 

```bash
cd backend
mvn spring-boot:run


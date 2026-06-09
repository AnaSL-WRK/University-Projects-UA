# SQA Tools & Practices

## 1. Objetivo
Definir o baseline de SQA a aplicar desde I1, cobrindo gestão ágil, estratégia de testes, qualidade de código e práticas DevOps, em linha com o checklist PR1–PR22.

## 2. Gestão Ágil (PR1–PR5)
- **Jira (Scrum)**: épicos, user stories, tarefas; story points e AC obrigatórios.
- **Xray**: gestão de testes e cobertura de requisitos (traceability).
- **Workflow**: To Do → In Progress → In Review → Ready for Test → Done.
- **Integração Git**: branches por história; PR obrigatório.

## 3. Estratégia de Testes (PR6–PR11)

### Unit Testing
- JUnit 5 + Mockito  
- Foco em regras de negócio (ex.: conflitos de reserva)

### Integration Testing
- Testcontainers (PostgreSQL)
- RestAssured para teste da API
- Perfis Maven: `unit`, `integration`, `e2e`

### BDD & Acceptance Testing
- AC escritos em Gherkin (Given/When/Then)
- Ligados ao Xray conforme PR6

### Non-functional Testing
- k6 para performance (planeado I3)
- Dependency-Check para segurança

## 4. Qualidade de Código (PR12–PR15)
- SonarCloud/Qube (Clean-as-you-Code)
- Cobertura: JaCoCo
- Code style: Spotless/Checkstyle
- Revisão obrigatória em PRs

## 5. DevOps (PR16–PR22)
- CI automático (GitHub Actions)
- CD introdutório em I3 e completo em I4
- Docker como base do ambiente
- Observabilidade com Actuator + métricas (PR22)

## 6. Definition of Done (DoD)
- CI verde
- Cobertura mínima atingida
- Sonar sem blockers
- PR revisto e AC validados

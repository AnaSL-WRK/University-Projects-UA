# CI Pipeline, Quality Gate Enforcement & Merge Request Policy – Iteration I2

## 1. Introdução
Este documento formaliza a política de CI/CD, validação de código e controlo de merges, conforme requerido pelas guidelines TQS para a Iteração I2.  

---

## 2. CI Pipeline (GitHub Actions)

### 2.1 Estrutura
A pipeline é composta por dois jobs:

1. **build**  
   - Compilação Maven  
   - Testes unitários  
   - Testes de integração  
   - Geração de relatório JaCoCo  
   - Publicação de artefactos  
   - Publicação de JUnit summary  

2. **sonar**  
   - Reutiliza artefactos  
   - Analisa cobertura  
   - Executa SonarCloud  
   - Decora Pull Requests com findings  

Pipeline completa em:  
`.github/workflows/ci.yml`

### 2.2 Eventos que disparam a pipeline
- `push` para `main` e `dev`  
- `pull_request` para `main` e `dev`  

---

## 3. Quality Gate Enforcement

### 3.1 Configuração do SonarCloud
O projeto aplica o modelo Clean-as-You-Code:
- Nenhum **Blocker** ou **Critical Issue**  
- Cobertura mínima ≥ 60% (aumenta ao longo do projeto)  
- 0 vulnerabilidades  
- Duplicação ≤ 3%  

### 3.2 Regra de bloqueio
**Nenhum Pull Request pode ser mergeado se o QG do SonarCloud falhar.**

O GitHub está configurado com:
- **Required Check**: `SonarCloud Code Analysis`  
- **Required Check**: `CI – Build & Test`  

---

## 4. Merge Request Policy

### 4.1 Regras Obrigatórias
Para aceitar um merge:

1. CI verde (testes + build)  
2. SonarCloud aprovado (QG)  
3. 1 review obrigatório por membro da equipa  
4. Nenhuma mudança pode ser feita diretamente em `main`  
5. Todas as branches devem seguir o padrão:  
   `feature/<ISSUE_ID>-short-description`  
6. O merge só pode ser feito via Pull Request

### 4.2 Conteúdo obrigatório nos PRs
- Link para a User Story associada  
- Evidência de testes (print automático do JUnit summary)  
- Lista de mudanças relevantes  
- Confirmação explícita de que a funcionalidade cumpre os AC

### 4.3 Política de Branches
- `main`: versão estável  
- `dev`: integração contínua  
- `feature/*`: desenvolvimento de funcionalidades  
- `hotfix/*`: correções urgentes  

---

## 5. Resultados da Implementação
- Zero merges inválidos desde início da política  
- Cobertura e qualidade melhoraram gradualmente  
- Redução significativa de regressões  

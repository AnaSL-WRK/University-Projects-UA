# Testes de Interface — Barra de Pesquisa (US 1.1)

## Objetivo
Garantir o correto funcionamento da barra de pesquisa no frontend:
- Atualiza resultados dinamicamente
- Mostra paginação correta
- Mostra itens ao carregar a página
- Faz pedidos ao backend corretamente

---

# TESTE 1 — Carregamento inicial mostra todos os equipamentos

**Given:** O utilizador abre `index.html`  
**When:** A página é carregada  
**Then:**  
- É mostrado o texto “Encontrados X resultados”  
- São exibidos os primeiros 5 items (página 1)  
- O botão “Seguinte” está ativo se X > 5  
- O botão “Anterior” está desativado

---

# TESTE 2 — Pesquisa por palavra chave

**Given:** A página inicial está carregada  
**When:** O utilizador escreve `"surf"` e clica **Pesquisar**  
**Then:**  
- O frontend faz GET `/items?search=surf&page=0&size=5`  
- Apenas items relacionados com surf aparecem  
- Devolve estrelas, preço, condição, data  
- Se houver mais que 5, “Seguinte” aparece

---

# TESTE 3 — Pesquisa sem resultados

**Given:** A página inicial está aberta  
**When:** O utilizador pesquisa `"zzzzzz"`  
**Then:**  
- O backend responde `content: []`  
- O frontend mostra “Nenhum item encontrado.”  
- Paginação desaparece

---

# TESTE 4 — Atualização dos cards

**Given:** Uma pesquisa válida (“futebol”)  
**When:** Os resultados são carregados  
**Then:** Cada card apresenta:  
- Nome  
- Descrição  
- Preço por hora  
- Estrelas de avaliação  
- Nº avaliações  
- Bolinha do estado (cor correta)  
- Data de atualização/criação  
- Categoria

---

# TESTE 5 — Paginação Manual

**Given:** A pesquisa “a” devolve mais de 5 resultados  
**When:** O utilizador clica “Seguinte”  
**Then:**  
- O frontend faz GET `/items?search=a&page=1&size=5`  
- Novos itens são mostrados  
- “Anterior” fica ativo

**When:** O utilizador clica “Anterior”  
**Then:**  
- Regressa à página 0  
- Mostra novamente os primeiros 5 itens

---

# TESTE 6 — Campo de pesquisa vazio

**Given:** O utilizador apagou tudo do campo  
**When:** Clica em Pesquisar  
**Then:**  
- GET `/items?page=0&size=5`  
- Mostra todos os itens paginados  
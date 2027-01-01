# Fases de desenvolvimento

## Como rodar cada fase

1. Abra uma conversa nova no Claude Code, na raiz do repositório.
2. Cole o prompt abaixo, trocando o código da fase:

   ```
   Execute a fase L1 de docs/FASES.md. Leia antes o CLAUDE.md e as seções
   da docs/ESPECIFICACAO.md citadas na fase. Primeiro me mostre o plano e
   espere minha aprovação. Não faça nada das próximas fases.
   ```

3. Revise o código com a lista "O que revisar".
4. Peça os ajustes na mesma conversa. Quando aprovar, faça o commit e marque a fase aqui.

Se durante a revisão você mudar uma regra, atualize a especificação junto. As próximas fases leem dela.

## Progresso

**Backend**
- [x] B0 Fundação
- [x] B1 Classificação de gasto
- [x] B2 Tipo de gasto
- [x] B3 Gasto avulso
- [x] B4 Gasto recorrente
- [x] B5 Tipo de receita
- [x] B6 Receita
- [x] B7 Relatório anual
- [x] B8 Docker do backend e revisão geral

**Login e isolamento (backend)**
- [x] L1 Usuários e sessão
- [ ] L2 Dados separados por usuário
- [ ] L3 Row Level Security

**Frontend**
- [ ] F0 Fundação
- [ ] L4 Telas de cadastro e login
- [ ] F1 Classificações e tipos de gasto
- [ ] F2 Gastos
- [ ] F3 Receitas
- [ ] F4 Relatório
- [ ] F5 Docker completo

Siga a ordem desta lista: login no backend, F0, L4 e depois F1 a F5. Assim as telas já nascem com usuário. Se o frontend já estiver pronto, faça a L4 logo após a L3.

---

# Backend

## B0. Fundação

**Objetivo:** projeto sobe, conecta no banco e está pronto para receber os contextos.
**Especificação:** 1.8.

**Entregar**
- `.gitignore` revisado e `.env.example` (o repositório git já existe).
- Projeto Gradle em `backend/`, pacote base `quintino.finapp` (o esqueleto já existe; completar o que faltar), com as dependências do `CLAUDE.md`, Actuator e validação.
- `docker-compose.yml` só com o banco: `postgres:18`, healthcheck, porta em `127.0.0.1` e volume nomeado em `/var/lib/postgresql` (no 18 o caminho mudou; não use `/var/lib/postgresql/data`).
- Configuração da aplicação por variáveis de ambiente, Flyway ativo e `ddl-auto=validate`.
- No pacote `shared`: bean `Clock`, exceções de negócio e tratamento global com `ProblemDetail`.
- Base de teste com Testcontainers e um teste que sobe o contexto.

**O que revisar**
- [ ] `./gradlew build` passa e `/actuator/health` responde UP.
- [ ] Java 25 e Spring Boot 4.2.x, sem versão SNAPSHOT, M ou RC.
- [ ] Nenhuma senha real no repositório; `.env` ignorado pelo git.
- [ ] Nenhuma entidade criada ainda.
- [ ] Pacotes, classes e propriedades próprias em inglês.

## B1. Classificação de gasto

**Objetivo:** primeira fatia completa. Ela define o padrão que as demais vão copiar, então revise com mais calma.
**Especificação:** 1.1, 2, 3.

**Entregar**
- Migration, entidade, repository, service, controller e DTOs.
- Testes unitários do service: criar, editar, nome duplicado (inclusive com maiúsculas diferentes), não encontrado.
- Teste do controller: validação responde 400 e DELETE responde 405.

**O que revisar**
- [ ] Não há método de exclusão no service nem no controller.
- [ ] Controller sem regra de negócio e sem expor a entidade.
- [ ] Editar mantendo o próprio nome não acusa duplicidade.
- [ ] Tabela, colunas, endpoint, payload, classes, métodos e testes em inglês, com os nomes do glossário.
- [ ] O estilo do código agrada. É agora que se muda.

## B2. Tipo de gasto

**Objetivo:** cadastro de tipos com tag opcional.
**Especificação:** 1.2, 2, 3.

**Entregar**
- Migration com índice único em `lower(name)`, entidade com `classificationId` (`Long`, opcional), e as demais camadas.
- `ExpenseClassificationService.findAllByIds`, para a listagem mostrar o nome da tag.
- Testes unitários: com e sem classificação, classificação inexistente, nome duplicado, trocar e remover a classificação.
- Teste com Testcontainers do índice: "Mercado" e "mercado" não coexistem.
- Teste do controller: DELETE responde 405.

**O que revisar**
- [ ] Não há exclusão física nem lógica: nenhum `deleted_at`, `active` ou método de exclusão.
- [ ] `ExpenseTypeService` usa `ExpenseClassificationService`, não o repository dela.
- [ ] `ExpenseType` guarda só o id da classificação, sem relacionamento JPA; a chave estrangeira está na migration.
- [ ] A listagem faz duas consultas no total, não uma por tipo (veja o log SQL).

## B3. Gasto avulso

**Objetivo:** lançar, listar, editar e excluir gastos sem recorrência.
**Especificação:** 1.3, 2, 3.

**Entregar**
- Migration, entidade e demais camadas de `expense`.
- CRUD com filtros por ano, mês e tipo, paginado. O POST já devolve lista.
- Testes unitários: data padrão com `Clock` fixo, data retroativa, tipo inexistente, valor zero ou negativo, edição, exclusão.
- Teste com Testcontainers dos filtros.

**O que revisar**
- [ ] Sem data informada, grava hoje no fuso de São Paulo.
- [ ] Lançar um gasto com tipo inexistente responde 422, não erro 500 do banco.
- [ ] `Expense` guarda só `expenseTypeId`, e os nomes dos tipos são buscados em uma única consulta por página.
- [ ] Não existe dependência circular entre services.
- [ ] Valor é `BigDecimal` em todo o caminho.

## B4. Gasto recorrente

**Objetivo:** gerar cópias mensais do gasto, para prever os próximos meses.
**Especificação:** 1.3 (edição e exclusão), 1.4.

**Entregar**
- Classe pura em `shared` que recebe data inicial e quantidade e devolve as datas. Será reaproveitada na B6.
- `recurrenceCount` no POST, gravando N registros independentes em uma transação. Sem migration nova: nada sobre a recorrência é guardado.
- Testes unitários: 12 vezes; início em 31/01, em ano comum e bissexto; virada de ano; limites 1, 2, 60 e 61; início retroativo.
- Testes provando que as cópias têm o mesmo tipo, valor e descrição, e que editar ou excluir uma não altera as outras.

**O que revisar**
- [ ] 31/01 gera 28/02 e depois **31/03**, não 28/03.
- [ ] Quantidade 12 cria 12 registros, não 13; 60 é aceito e 61 responde 400.
- [ ] Não existe coluna, campo ou tabela de recorrência ou parcela.
- [ ] O request do PUT não tem `recurrenceCount`.
- [ ] Teste à mão: crie 3 meses de Água a 50,00, mude o 2º para 55,94 e confira que o 1º e o 3º continuam 50,00.

## B5. Tipo de receita

**Objetivo:** cadastro de tipos de receita com natureza opcional.
**Especificação:** 1.5, 2, 3.

**Entregar**
- Todas as camadas no contexto `income`, com enum `IncomeNature` gravado como texto.
- Testes equivalentes aos da B2.

**O que revisar**
- [ ] Mesmo padrão da B2, sem herança ou classe genérica forçada entre gasto e receita.
- [ ] Natureza pode ser nula, e valor inválido responde 400.

## B6. Receita

**Objetivo:** lançar receitas avulsas e recorrentes.
**Especificação:** 1.4, 1.6, 2, 3.

**Entregar**
- CRUD, filtros e recorrência, reaproveitando o cálculo de datas da B4.
- Testes equivalentes aos da B3 e da B4.

**O que revisar**
- [ ] O cálculo de datas não foi duplicado.
- [ ] Edição e exclusão afetam só um registro.
- [ ] O contexto `income` não depende do contexto `expense`.

## B7. Relatório anual

**Objetivo:** a visão anual por tipo e mês, calculada pelo banco.
**Especificação:** 1.7, 3, 4.

**Entregar**
- Consultas de soma agrupadas por tipo e mês nos repositories de gasto e de receita, expostas pelos respectivos services.
- As somas trazem só o id do tipo; os nomes vêm de `ExpenseTypeService.findAllByIds`.
- `ReportService` que monta as 12 colunas, os totais e o saldo.
- Testes unitários da montagem: mês vazio, saldo negativo, ano sem lançamentos.
- Teste com Testcontainers usando a massa da seção 4.

**O que revisar**
- [ ] O resultado bate com a tabela da seção 4: saldo de 1.000,00 em janeiro, −100,00 em fevereiro e 450,00 no ano.
- [ ] A soma é feita em SQL, sem carregar todos os gastos em memória.
- [ ] 31/12 e 01/01 caem nos anos certos.
- [ ] Meses futuros com recorrência aparecem.

## B8. Docker do backend e revisão geral

**Objetivo:** backend empacotado e consistente antes de iniciar o frontend.

**Entregar**
- `backend/Dockerfile` em múltiplos estágios, com JRE 25 e usuário sem root.
- Serviço `backend` no compose, esperando o banco ficar saudável.
- Swagger UI funcionando e `README.md` com instruções.
- Relatório de revisão do backend inteiro contra o `CLAUDE.md` e a especificação. **Listar os problemas primeiro e corrigir só os aprovados.**

**O que revisar**
- [ ] `docker compose up -d --build` sobe do zero, e os dados sobrevivem a `docker compose down` e `up`.
- [ ] Este comando não encontra nada: `grep -rE "@(ManyToOne|OneToOne|OneToMany|ManyToMany|JoinColumn|JoinTable|ElementCollection)" backend/src/main`
- [ ] Percorra o fluxo completo pelo Swagger: classificação, tipo, gasto recorrente, receita, relatório.

---

# Login e isolamento (backend)

A partir da L1 o backend exige login. Até a L4, teste pelo Swagger ou pelo Postman.

## L1. Usuários e sessão

**Objetivo:** cadastrar, entrar e sair. Os dados ainda não são separados.
**Especificação:** 1.8, 2.1, 2.2 (`app_user`), 3.1, 3.3.

**Entregar**
- Migration de `app_user` e contexto `user`, com os mesmos subpacotes por camada dos demais.
- Configuração do Spring Security: sessão no servidor, `csrf.spa()`, `anyRequest().authenticated()` e respostas 401 e 403 em `ProblemDetail`.
- Login pelo `formLogin` do Spring Security, com `loginProcessingUrl` e handlers que devolvem 204 ou 401. **Não escrever um controller de login**: o filtro pronto já troca o id da sessão e salva o contexto corretamente.
- Hash com o `DelegatingPasswordEncoder` padrão (BCrypt).
- `CurrentUserProvider` em `shared/security`.
- Swagger enviando o token CSRF (`springdoc.swagger-ui.csrf.enabled=true`).
- Postman: pasta de usuário e sessão, e um script na coleção que copie o cookie `XSRF-TOKEN` para o header `X-XSRF-TOKEN`. Os exemplos antigos devem voltar a funcionar após o login.
- Ajuste dos testes de controller existentes.
- Testes: e-mail com maiúsculas e espaços, e-mail repetido, senha curta ou com mais de 72 bytes, mesma resposta para e-mail inexistente e senha errada, sessão inválida após sair, POST sem CSRF.
- Teste que percorre **todas** as rotas registradas e garante 401 sem login, exceto as públicas da 3.3. Ele protege também as rotas futuras.

**O que revisar**
- [ ] No banco, `password_hash` começa com `{bcrypt}`.
- [ ] Senha e hash não aparecem em Response nem em log.
- [ ] O CSRF não foi desligado para "fazer funcionar".
- [ ] O cookie `JSESSIONID` muda após o login.

## L2. Dados separados por usuário

**Objetivo:** cada usuário só enxerga e altera o que é dele. É a fase mais importante; revise com calma.
**Especificação:** 1.9 (camadas 1 e 2), 2.2, 3.1, 3.3.

**Antes de rodar:** as cinco tabelas de dados precisam estar vazias, porque os registros antigos não têm dono. Ter usuários cadastrados não atrapalha.

**Entregar**
- Migration que adiciona `user_id` obrigatório nas cinco tabelas, troca os índices e cria as FKs compostas. Se houver dados, ela falha e não altera nada.
- `userId` em entidades, repositories e services, conforme "Isolamento entre usuários" do `CLAUDE.md`.
- Relatório e anos disponíveis filtrados por usuário.
- Testes unitários atualizados.
- Testes de isolamento com Testcontainers, por HTTP, com os usuários Ana e Bruno:
  - listar, buscar, editar e excluir pelo id do outro, em todos os endpoints existentes das cinco entidades;
  - criar e editar usando `typeId` ou `classificationId` do outro: 422;
  - filtrar por `typeId` do outro: lista vazia;
  - relatório e anos sem nenhum valor do outro;
  - os dois com um tipo "Mercado";
  - `userId` enviado no corpo: 400.
- Teste da FK composta: SQL direto ligando um gasto de Ana a um tipo de Bruno é recusado.

**O que revisar**
- [ ] `grep -rnE "(Jpa|Crud|ListCrud|PagingAndSorting)Repository" backend/src/main` encontra, no máximo, o repository de `User`.
- [ ] Toda `@Query` tem filtro de usuário. Leia uma por uma.
- [ ] `userId` não existe em nenhum Request ou Response.
- [ ] Registro de outro usuário responde 404, igual a um id que não existe.

## L3. Row Level Security

**Objetivo:** o banco barra o acesso mesmo se o código errar.
**Especificação:** 1.9 (camada 3), 2.3.

**Entregar**
- Migration que cria `finapp_app`, com a senha vinda de variável de ambiente, concede só `SELECT`, `INSERT`, `UPDATE` e `DELETE`, e ativa as políticas. Deve funcionar no volume já existente; script de inicialização do Docker não serve, porque só roda com o banco vazio.
- Backend conectando como `finapp_app` e Flyway como dono, com as variáveis novas no `.env.example` e no compose.
- `app.user_id` definido no início de toda transação com usuário logado, em **um único lugar** (ex.: `TransactionExecutionListener`), sem depender de cada service lembrar.
- Testes com Testcontainers conectando como `finapp_app`, por SQL direto **sem** filtro de usuário:
  - como Ana, `SELECT` só traz linhas de Ana, e `UPDATE` e `DELETE` nas de Bruno afetam zero linhas;
  - `INSERT` com `user_id` de Bruno é recusado;
  - sem usuário definido, nenhuma linha;
  - pool com uma única conexão: após uma transação de Ana, a seguinte não herda o usuário dela.

**O que revisar**
- [ ] `SELECT rolsuper, rolbypassrls FROM pg_roles WHERE rolname = 'finapp_app'` devolve falso nos dois.
- [ ] `finapp_app` não é dono de nenhuma tabela.
- [ ] O terceiro parâmetro de `set_config` é `true`.
- [ ] Os testes de isolamento da L2 passam rodando com `finapp_app`, não com o usuário dono.
- [ ] `docker compose up -d --build` funciona com o volume atual e também com um volume novo.

---

# Frontend

## F0. Fundação

**Objetivo:** aplicação abre, navega e conversa com o backend.

**Entregar**
- Projeto Vite com React e TypeScript em `frontend/`, com Tailwind, shadcn/ui, TanStack Query e React Router.
- Layout com menu: Relatório (inicial), Gastos, Receitas, Cadastros. Funciona também no celular.
- `lib/api.ts` com tratamento de `ProblemDetail`; formatadores de moeda e data, com testes.
- Proxy do Vite de `/api` para o backend, dispensando CORS.
- Seção no README explicando a estrutura para quem vem do backend.

**O que revisar**
- [ ] Arquivos, componentes, variáveis e rotas em inglês; textos da tela em português.
- [ ] `npm run lint`, `npm test` e `npm run build` passam.
- [ ] Com o backend desligado, aparece um erro compreensível.
- [ ] Você entendeu a explicação. Se não, peça outra antes de seguir.

## L4. Telas de cadastro e login

**Objetivo:** usar o sistema pela interface com o próprio usuário. Exige a F0 e a L3 prontas.
**Especificação:** 1.8, 3.3.

**Entregar**
- Telas de login e cadastro. Depois do cadastro, o usuário já entra automaticamente.
- Rotas internas protegidas: sem sessão, vai para o login e depois volta à página pedida. Aceitar só caminho interno nessa volta.
- Nome do usuário e botão "Sair" no menu.
- `lib/api.ts` lendo o cookie `XSRF-TOKEN` **a cada requisição**, porque ele muda após o login, e tratando 401.
- Cache limpo ao entrar, ao sair e ao receber 401.
- Testes dos formulários, da rota protegida e da limpeza do cache.
- README: variáveis novas e como cadastrar o primeiro usuário.

**O que revisar**
- [ ] Entre com Ana, saia e entre com Bruno **na mesma aba**: nada de Ana aparece, nem por um instante. Repita ao fim de cada tela nova.
- [ ] Após sair, o botão voltar do navegador não mostra dados.
- [ ] Nada do usuário em `localStorage` ou `sessionStorage`.
- [ ] E-mail já cadastrado e senha errada mostram mensagens claras.

## F1. Classificações e tipos de gasto

**Objetivo:** primeira tela completa; define o padrão visual das demais.
**Especificação:** 1.1, 1.2, 3.

**Entregar**
- Classificações: listar, criar, editar.
- Tipos de gasto: listar com a tag, criar, editar.
- Nenhum botão de excluir nestas telas.
- Mensagem para o usuário novo, que começa sem nenhum tipo ou classificação.
- Testes dos formulários.

**O que revisar**
- [ ] Erro do backend (ex.: nome duplicado) aparece no formulário.
- [ ] A lista atualiza sozinha após salvar.
- [ ] O visual agrada. As próximas telas vão copiá-lo.

## F2. Gastos

**Objetivo:** lançar e consultar gastos.
**Especificação:** 1.3, 1.4, 3.

**Entregar**
- Lista paginada com filtros de ano, mês e tipo, abrindo no mês atual e permitindo limpar o período para ver todo o histórico.
- Formulário com tipo, valor em formato brasileiro, data de hoje preenchida e descrição.
- Opção "recorrente" que revela a quantidade (de 2 a 60) e mostra o resumo: "12 lançamentos, de 10/01/2026 a 10/12/2026".
- Destaque para lançamentos futuros.
- Edição rápida do valor, já que ajustar a estimativa ao valor real é a ação mais comum; exclusão com confirmação.
- Testes do campo de valor e do formulário recorrente.

**O que revisar**
- [ ] Digitar `1.215,50` grava 1215.50.
- [ ] A data não muda um dia ao salvar e reabrir.
- [ ] O histórico completo de um tipo antigo pode ser consultado.

## F3. Receitas

**Objetivo:** cadastros e lançamentos de receita.
**Especificação:** 1.4, 1.5, 1.6, 3.

**Entregar**
- Tipos de receita com natureza fixo, variável ou não informada: listar, criar e editar, sem botão de excluir.
- Lançamento de receitas com os recursos da F2.
- Componentes comuns extraídos para `components/` quando a duplicação for real.
- Testes dos formulários.

**O que revisar**
- [ ] O comportamento é igual ao de gastos.
- [ ] As telas de gasto continuam funcionando após a extração.

## F4. Relatório

**Objetivo:** ver o ano inteiro em uma tabela.
**Especificação:** 1.7, 3.

**Entregar**
- Tabela anual com tipos nas linhas, meses nas colunas e total no fim, com seletor de ano.
- Linhas de receitas, gastos e, por último, saldo. Saldo negativo com sinal e cor, não só cor.
- Primeira coluna e cabeçalho fixos na rolagem; mês atual destacado; meses futuros diferenciados.
- Testes de renderização, incluindo saldo negativo.

**O que revisar**
- [ ] Lance os dados da seção 4 da especificação e compare com o resultado esperado.
- [ ] Lançar um gasto e voltar ao relatório mostra o valor atualizado.
- [ ] A tabela é legível no celular.

## F5. Docker completo

**Objetivo:** um comando sobe tudo.

**Entregar**
- `frontend/Dockerfile` em múltiplos estágios, servindo com nginx e repassando `/api` ao backend.
- Serviço `frontend` no compose, com porta em `127.0.0.1`.
- README final: subir, parar, fazer backup e restaurar o banco.
- Revisão do frontend contra o `CLAUDE.md`. **Listar os problemas primeiro e corrigir só os aprovados.**

**O que revisar**
- [ ] Em uma pasta limpa, copiar `.env.example` para `.env` e rodar `docker compose up -d --build` basta.
- [ ] Atualizar a página dentro de `/expenses` não dá 404.
- [ ] O backup foi restaurado de verdade ao menos uma vez.

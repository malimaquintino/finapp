# Controle de Gastos

Sistema pessoal de controle financeiro: lançamento de gastos e receitas (com recorrência) e um relatório anual por mês.

É uma **POC para rodar localmente, com vários usuários**. Cada usuário vê e altera somente os próprios dados, e não há administrador. Prefira a solução simples e não adicione infraestrutura de produção, mas **nunca simplifique o isolamento entre usuários**.

- Regras de negócio, modelo de dados e API: `docs/ESPECIFICACAO.md`. É a fonte da verdade.
- Fases de desenvolvimento: `docs/FASES.md`.

## Como trabalhar

- Execute **somente a fase pedida**. Não adiante código de fases seguintes.
- Antes de codar, leia a fase e as seções da especificação que ela cita, e apresente um plano curto com os arquivos que serão criados ou alterados.
- Se a especificação for ambígua ou contraditória, pergunte. Não invente regra de negócio.
- Não adicione dependência que não esteja listada aqui sem explicar o motivo e pedir aprovação.
- Ao terminar: rode build e testes, mostre o resultado real, liste os arquivos alterados e as decisões tomadas. **Não faça commit**; eu reviso antes.

## Idioma

- **Todo o código em inglês, no backend e no frontend:** pacotes, classes, métodos, variáveis, constantes, enums, arquivos, componentes, rotas, testes e comentários.
- **Também em inglês:** tabelas, colunas, índices, constraints, migrations, endpoints, parâmetros e campos de request e response.
- **Em português:** só o que o usuário lê (textos da tela e mensagens de erro exibidas) e a documentação em `docs/` e no README.
- Use os nomes do glossário da especificação (seção 2.1). Não crie sinônimos: é `Expense`, nunca `Spending` ou `Cost`.

## Stack

| Parte | Tecnologia |
|---|---|
| Backend | Java 25, Spring Boot 4.2.x (último patch estável; 4.2.1 em dez/2026), Gradle (Groovy DSL) com wrapper |
| Persistência | PostgreSQL 18, Spring Data JPA, Flyway |
| Segurança | Spring Security, com sessão no servidor e login por e-mail e senha |
| Documentação da API | springdoc-openapi 3.3.x (linha compatível com Boot 4.2) |
| Testes do backend | JUnit, Mockito, AssertJ; Testcontainers para consultas no banco |
| Frontend | React, TypeScript, Vite, Tailwind CSS, shadcn/ui |
| Dados e formulários | TanStack Query, React Router, React Hook Form, Zod |
| Testes do frontend | Vitest, Testing Library |
| Ambiente | Docker Compose |

Use versões estáveis. Em dez/2026 o `typescript-eslint` só aceita TypeScript abaixo de 6.1, então **não instale o TypeScript 7** enquanto isso não mudar. Em outros conflitos, use a maior versão compatível com ambas; não use `--force` nem `--legacy-peer-deps`.

### Atenção: Spring Boot 4 é diferente do 3

Muitos exemplos antigos não valem. Confira na documentação oficial em caso de dúvida.

- Starter web: `spring-boot-starter-webmvc`.
- Flyway: `spring-boot-starter-flyway` mais `flyway-database-postgresql`.
- Testes têm starters próprios por tecnologia (ex.: `spring-boot-starter-webmvc-test`).
- Segurança: `spring-boot-starter-security` e, nos testes, `spring-boot-starter-security-test`.
- Spring Security 7: configuração só com lambdas; CSRF para SPA com `csrf(csrf -> csrf.spa())`.
- Use `@MockitoBean`; `@MockBean` não existe mais.
- Jackson 3: pacotes `tools.jackson.*` (as anotações continuam em `com.fasterxml.jackson.annotation`).
- Testcontainers 2: artefatos `testcontainers-postgresql` e `testcontainers-junit-jupiter`.

## Estrutura do repositório

```
/
├── CLAUDE.md
├── docker-compose.yml
├── .env.example
├── docs/
├── backend/
└── frontend/
```

## Regras do backend

Monolito dividido em pacotes por contexto:

```
quintino.finapp
├── shared             # erros, Clock, validações, paginação, cálculo de recorrência
│   └── security       # configuração de segurança, CurrentUserProvider
├── user               # User: cadastro e sessão
├── expense
│   ├── classification # ExpenseClassification
│   ├── type           # ExpenseType
│   └── entry          # Expense
├── income
│   ├── type           # IncomeType
│   └── entry          # Income
└── report             # sem entidade, só consulta
```

Cada contexto é dividido em subpacotes por camada, e os testes espelham os mesmos pacotes:

```
expense.classification
├── controller   # controller, Request e Response
├── entity       # entidade e enums
├── repository
└── service
```

O `report` tem só `controller` e `service`. O repository é `public` para o service enxergá-lo, mas continua valendo a regra: só o service da própria entidade o usa.

- **Proibido qualquer relacionamento JPA entre classes:** `@ManyToOne`, `@OneToOne`, `@OneToMany`, `@ManyToMany`, `@JoinColumn`, `@JoinTable` e `@ElementCollection`. Uma entidade nunca tem outra entidade como atributo.
- A entidade guarda só o id da outra, em coluna simples: `@Column(name = "expense_type_id") private Long expenseTypeId;`
- A chave estrangeira existe **no banco**, criada pela migration. O service valida antes se o id existe, para devolver um erro claro.
- Cada entidade tem o seu repository e o seu service.
- **Só gasto e receita podem ser excluídos**, com exclusão física. Classificações e tipos não têm DELETE, exclusão lógica nem situação ativo/inativo.
- Um service só acessa o **próprio** repository. Para dados de outra entidade, chama o service dela.
- Fluxo: Controller → Service → Repository. Controller não tem regra de negócio, e a API nunca recebe nem devolve entidade.
- **A conversão entre DTO e entidade fica no controller.** O service não conhece `Request` nem `Response`: recebe valores simples e devolve entidade (ex.: `ExpenseClassificationResponse.from(service.create(request.name()))`).
- **O controller chama só o service da própria entidade.** Buscar e combinar dados de outras entidades é papel do service, que devolve um `record` próprio no pacote `service`, sem sufixo `Response` (ex.: `ClassifiedExpenseType`).
- DTOs são `record`, com sufixo `Request` ou `Response`, e validação Bean Validation no Request.
- `@Transactional` no service; `readOnly = true` nas leituras. `spring.jpa.open-in-view=false`.
- Evite N+1: para mostrar nomes em uma listagem, junte os ids da página e busque todos de uma vez pelo service da outra entidade (ex.: `expenseTypeService.findAllByIds(ids)`). Nunca busque um por um dentro do laço.
- Dinheiro é `BigDecimal` / `numeric(15,2)`. Nunca `double` ou `float`.
- Data de lançamento é `LocalDate`. "Hoje" vem de um bean `Clock` em `America/Sao_Paulo`, nunca de `LocalDate.now()` sem argumento.
- Schema só muda por migration Flyway. `ddl-auto=validate`. Nunca edite migration já commitada; crie outra.
- Erros em `ProblemDetail` via `@RestControllerAdvice`: 400 validação, 404 não encontrado, 409 conflito, 422 regra de negócio.
- Injeção por construtor. Sem Lombok.
- Todo endpoint novo ou alterado entra na coleção do Postman, `backend/finapp.postman_collection.json`, na mesma fase: uma pasta por recurso e ao menos um exemplo por endpoint.

### Isolamento entre usuários

Regra mais importante do projeto. Vale para `ExpenseClassification`, `ExpenseType`, `Expense`, `IncomeType` e `Income`.

- O id do usuário vem **somente da sessão**, pelo `CurrentUserProvider`. Nunca de path, query, header ou corpo, e nunca aparece em Response.
- O controller obtém o `userId` no `CurrentUserProvider` e o passa como **primeiro parâmetro** do service, que o repassa ao repository e aos outros services. O service não consulta a sessão.
- Os repositories dessas entidades estendem `org.springframework.data.repository.Repository`, **não** `JpaRepository` nem `CrudRepository`. Assim `findById(id)`, `findAll()` e `deleteById(id)` não existem, e buscar sem usuário nem compila.
- Toda consulta declarada filtra por usuário: `findByIdAndUserId(id, userId)`. Vale também para JPQL, SQL nativo, somas, contagens e `findAllByIds`.
- `userId` é uma coluna simples (`Long`), definida só na criação, com `updatable = false`.
- Registro de outro usuário é tratado como **inexistente**: 404 pela URL, 422 quando o id vem no corpo. Nunca 403, que confirmaria a existência.
- Todo endpoint exige login, exceto os públicos da seção 3.3 da especificação. Use `anyRequest().authenticated()`.
- Endpoint novo só é aceito com teste de isolamento usando dois usuários.
- Nunca registre em log senha, hash ou cookie de sessão.

### Testes

- Todo service tem teste unitário com Mockito, sem subir o Spring. Cubra caminho feliz, erros e casos de borda.
- Consultas escritas à mão e índices únicos têm teste com Testcontainers, não com H2.
- Nome do teste descreve o comportamento: `shouldRejectDuplicatedNameIgnoringCase`.
- Não apague nem enfraqueça teste para ele passar.

## Regras do frontend

```
src/
├── components/   # reutilizáveis; components/ui é do shadcn
├── features/     # auth, expense-classifications, expense-types, expenses, income-types, incomes, report
├── lib/          # cliente HTTP, formatadores
└── routes/
```

- TypeScript `strict`, sem `any`.
- Dados do servidor ficam no TanStack Query, não em `useState` nem `useEffect` com fetch.
- Formulários com React Hook Form e Zod.
- Chamadas à API passam por `lib/api.ts`, sempre com caminho relativo `/api`.
- A sessão fica em cookie `HttpOnly`. Não guarde senha, token nem dados do usuário em `localStorage` ou `sessionStorage`.
- Ao entrar, ao sair e ao receber 401, limpe todo o cache do TanStack Query (`queryClient.clear()`).
- Textos da interface em português; valores em `R$ 1.234,56`; datas em `dd/mm/aaaa`.
- Data trafega como texto `aaaa-mm-dd`. Não use `new Date("aaaa-mm-dd")`: o fuso pode mudar o dia.
- Toda tela trata carregando, vazio e erro. Excluir gasto ou receita sempre pede confirmação.
- **O dono do projeto não conhece frontend moderno.** Ao fim de cada fase de frontend (F0 a F5 e L4), explique em linguagem simples o que cada arquivo faz, comparando com conceitos do backend quando ajudar.

## Comandos

```bash
docker compose up -d db                      # só o banco
cd backend && ./gradlew build                 # build e testes (exige Docker)
cd backend && ./gradlew bootRun
cd frontend && npm run dev
cd frontend && npm run lint && npm test && npm run build
docker compose up -d --build                 # tudo: banco e backend (frontend a partir da fase F5)
```

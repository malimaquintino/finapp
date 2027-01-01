# Especificação

Itens marcados com **[decisão]** não estavam no pedido original. São a opção mais simples para cada lacuna; altere aqui antes de rodar a fase correspondente.

## 1. Regras de negócio

### 1.1 Classificação de gasto

Tag livre criada pelo usuário: "Fixo", "Desnecessário" etc.

- Criar, listar e editar o nome.
- **Não pode ser excluída.** Não existe endpoint DELETE nem botão de excluir.
- Nome obrigatório, até 60 caracteres, único por usuário, sem diferenciar maiúsculas. **[decisão]**
- Espaços no início e no fim do nome são removidos, aqui e nos tipos de gasto e de receita. **[decisão]**

### 1.2 Tipo de gasto

Ex.: Água, Luz, Mercado, Financiamento do carro.

- Nome obrigatório (até 80 caracteres) e classificação opcional.
- Pode ser editado, inclusive trocar ou remover a classificação. Editar sem informar a classificação a remove. **[decisão]**
- **Não pode ser excluído.** Não existe endpoint DELETE nem botão de excluir. Um tipo que deixou de fazer sentido continua cadastrado, e o histórico dele fica sempre disponível.
- Nome único por usuário, sem diferenciar maiúsculas. **[decisão]**

### 1.3 Gasto

- Tipo: obrigatório.
- Valor: obrigatório, maior que zero, duas casas decimais.
- Data: na criação, se não informada, usa hoje. Na edição é obrigatória, para o lançamento não mudar de mês sem querer. **[decisão]** Aceita data passada ou futura, com ano entre 2000 e 2100, para barrar erro de digitação. **[decisão]**
- Descrição: opcional, até 255 caracteres. **[decisão]** Serve para detalhar o lançamento. Texto em branco vale como não informada.
- Editar altera **somente aquele registro**: tipo, valor, data e descrição. Os outros meses nunca mudam junto.
- Qualquer gasto pode ser excluído (passado, atual ou futuro). A exclusão é física e afeta **somente aquele registro**.

### 1.4 Recorrência (gastos e receitas)

Serve para dar uma **previsão aproximada** dos próximos meses. Exemplo: a conta de água é estimada em R$ 50,00 por mês; quando chega a conta real de R$ 49,50 ou R$ 55,94, o usuário edita o registro daquele mês.

- Opcional, informada só na criação, com a quantidade de vezes.
- O sistema cria **N cópias independentes**, uma por mês, com o mesmo tipo, valor e descrição. Só a data muda.
- Depois de criadas, são registros comuns: **não há vínculo entre elas, nem número de parcela, nem marca de recorrência no banco**. Cada uma é editada ou excluída manualmente.
- A quantidade é o total de registros, contando o primeiro: 12 gera o atual e mais 11. Mínimo 2, **máximo 60**.
- Todos os registros são gravados na mesma transação.
- Cada data é calculada **a partir da data original**, nunca da anterior: 31/01, 28/02, 31/03, 30/04. **[decisão]**
- O limite de ano (1.3) vale para a data informada; as cópias podem passar dele.

### 1.5 Tipo de receita

- Nome obrigatório (até 80 caracteres) e natureza opcional: fixo (`FIXED`) ou variável (`VARIABLE`).
- **Não pode ser excluído**, como o tipo de gasto (1.2). Pode ser editado, inclusive a natureza. Editar sem informar a natureza a remove. **[decisão]**
- Nome único por usuário, sem diferenciar maiúsculas. **[decisão]**

### 1.6 Receita

Mesmas regras do gasto (1.3) e da recorrência (1.4), usando o tipo de receita.

### 1.7 Relatório anual

Tabela com uma linha por tipo de gasto e uma coluna por mês.

- Abre no ano vigente; o único filtro é o ano.
- Célula é a **soma** dos gastos do tipo no mês. Três lançamentos de Mercado em março viram um valor.
- Inclui gastos passados e futuros.
- Mostra os tipos com ao menos um gasto no ano, em ordem alfabética. **[decisão]**
- Linhas finais: total de receitas, total de gastos e, **por último, o saldo**. As duas de total são **[decisão]**, para explicar o saldo.
- Saldo do mês = receitas do mês − gastos do mês. Pode ser negativo.
- Coluna final com o total do ano. **[decisão]**
- Mês sem lançamento vale zero. Um ano sem lançamentos mostra só os totais, zerados.

### 1.8 Usuários e login

- Qualquer pessoa com acesso ao sistema pode se cadastrar com **nome, e-mail e senha**. Não há administrador nem perfis.
- Nome obrigatório, até 100 caracteres. Espaços nas pontas são removidos. **[decisão]**
- E-mail obrigatório, até 254 caracteres, guardado sem espaços nas pontas e em minúsculas. Único. Texto sem formato de e-mail é recusado. **[decisão]**
- Senha de 8 caracteres até 72 bytes (limite do BCrypt), sem outras exigências e sem remover espaços. Guardada só como hash. **[decisão]**
- Login com e-mail e senha. Se falhar, a mensagem é sempre "E-mail ou senha inválidos", sem dizer qual está errado.
- Sessão guardada no servidor, com cookie `HttpOnly` e `SameSite=Lax`. Expira após 8 horas sem uso. Reiniciar o backend desconecta todos. **[decisão]**
- Sair encerra a sessão no servidor.
- Usuário novo começa sem nenhum tipo ou classificação. **[decisão]**
- Sem confirmação de e-mail e sem recuperação de senha, porque o sistema não envia e-mail. **[decisão]**

Continua sendo uma POC local, com as portas do Docker presas a `127.0.0.1`. Antes de publicar na internet faltam, no mínimo: HTTPS com cookie `Secure`, limite de tentativas de login, confirmação de e-mail e recuperação de senha.

### 1.9 Isolamento entre usuários

- Classificações, tipos, gastos, receitas e relatórios pertencem a **um único usuário**. Nada é compartilhado.
- Um usuário nunca vê, altera, exclui nem usa em um lançamento algo de outro. Para ele, o registro alheio **não existe**.
- Nomes de classificação e de tipo são únicos **por usuário**: dois usuários podem ter "Mercado".

O isolamento tem três camadas, para que a falha de uma não exponha dados:

1. **Aplicação:** o usuário vem da sessão, e toda consulta filtra por ele.
2. **Chave estrangeira composta:** o banco recusa um gasto de um usuário que aponte para o tipo de outro.
3. **Row Level Security do PostgreSQL (RLS):** mesmo uma consulta que esqueça o filtro só enxerga linhas do usuário atual.

**Dados anteriores ao login:** não são aproveitados. O banco foi esvaziado, e cada usuário faz os próprios cadastros.

## 2. Modelo de dados

Tabelas e colunas em **inglês**. `FK` indica chave estrangeira **no banco**. Nas classes Java, cada uma é só um campo `Long` com o id, sem relacionamento JPA.

### 2.1 Glossário

As regras deste documento estão em português; o código usa **sempre** estes nomes.

| Regra de negócio | Classe | Tabela |
|---|---|---|
| Usuário | `User` | `app_user` |
| Classificação de gasto | `ExpenseClassification` | `expense_classification` |
| Tipo de gasto | `ExpenseType` | `expense_type` |
| Gasto | `Expense` | `expense` |
| Tipo de receita | `IncomeType` | `income_type` |
| Receita | `Income` | `income` |

| Termo | Nome no código |
|---|---|
| Nome, e-mail e senha do usuário | `name`, `email`, `password` (no banco, `passwordHash`) |
| Dono do registro | `userId` |
| Nome, valor, descrição | `name`, `amount`, `description` |
| Data do lançamento | `entryDate` |
| Natureza: fixo, variável | `IncomeNature`: `FIXED`, `VARIABLE` |
| Quantidade de vezes da recorrência (só no request de criação) | `recurrenceCount` |
| Criado em | `createdAt` |
| Relatório anual, saldo | `AnnualReport`, `balance` |

### 2.2 Tabelas

```
app_user                                     -- "user" é palavra reservada no PostgreSQL
  id             bigint identity PK
  name           varchar(100) not null
  email          varchar(254) not null       -- único em lower(email)
  password_hash  varchar(255) not null
  created_at     timestamptz  not null

expense_classification
  id          bigint identity PK
  user_id     bigint       not null FK app_user
  name        varchar(60)  not null          -- único em (user_id, lower(name))
  created_at  timestamptz  not null
  -- unique (id, user_id), alvo da FK composta

expense_type
  id                 bigint identity PK
  user_id            bigint      not null FK app_user
  name               varchar(80) not null    -- único em (user_id, lower(name))
  classification_id  bigint null
  created_at         timestamptz not null
  -- FK (classification_id, user_id) -> expense_classification (id, user_id)
  -- unique (id, user_id), alvo da FK composta

expense
  id               bigint identity PK
  user_id          bigint not null FK app_user
  expense_type_id  bigint not null
  amount           numeric(15,2) not null check (amount > 0)
  entry_date       date not null
  description      varchar(255) null
  created_at       timestamptz not null
  -- FK (expense_type_id, user_id) -> expense_type (id, user_id)
  -- índices: (user_id, entry_date), (user_id, expense_type_id, entry_date)

income_type
  id          bigint identity PK
  user_id     bigint      not null FK app_user
  name        varchar(80) not null           -- único em (user_id, lower(name))
  nature      varchar(10) null check (nature in ('FIXED','VARIABLE'))
  created_at  timestamptz not null
  -- unique (id, user_id), alvo da FK composta

income
  -- igual a expense, com income_type_id no lugar de expense_type_id
```

As FKs compostas ficam **só no banco**. Nas classes são dois campos `Long` comuns (`userId` e `expenseTypeId`), sem relacionamento JPA.

### 2.3 Row Level Security

- O backend conecta com o usuário de banco `finapp_app`: sem superusuário, sem `BYPASSRLS` e sem ser dono das tabelas. O Flyway continua com o usuário dono. Isso é essencial, porque superusuário e dono ignoram a RLS.
- As cinco tabelas com `user_id` (todas, menos `app_user`) têm RLS ativa e uma política, com `USING` e `WITH CHECK`:
  `user_id = nullif(current_setting('app.user_id', true), '')::bigint`
- No início de cada transação, o backend executa `set_config('app.user_id', <id da sessão>, true)`. O `true` limita o valor à transação, para ele não vazar para outra requisição pelo pool de conexões.
- Sem usuário definido, nenhuma linha aparece.
- `app_user` fica fora da RLS, porque o login precisa consultá-la antes de saber quem é o usuário. Só o contexto `user` a acessa.

## 3. API

Endpoints, parâmetros e payloads em **inglês**.

| Método | Caminho | Observação |
|---|---|---|
| GET, POST | `/api/expense-classifications` | |
| PUT | `/api/expense-classifications/{id}` | Sem DELETE |
| GET, POST | `/api/expense-types` | |
| PUT | `/api/expense-types/{id}` | Sem DELETE |
| GET | `/api/expenses?year=&month=&typeId=&page=&size=` | Filtros opcionais, mais recentes primeiro; `month` exige `year` |
| POST | `/api/expenses` | Devolve sempre uma lista com os registros criados |
| GET, PUT, DELETE | `/api/expenses/{id}` | Só o registro indicado |
| | `/api/income-types` e `/api/incomes` | Espelham as rotas de gasto; `income-types` também sem DELETE |
| GET | `/api/reports/annual?year=2026` | Sem `year`, usa o vigente |
| GET | `/api/reports/years` | Anos com lançamentos, mais o vigente, do mais recente para o mais antigo |

### 3.1 Convenções **[decisão]**

**Listas de classificações e tipos:** ordem alfabética, sem paginação.

**Listas de gastos e receitas:** paginadas. `page` começa em 0; `size` é 20 por padrão e vai até 100. Na mesma data, o último lançado aparece primeiro.

```json
{
  "items": [
    { "id": 1, "typeId": 4, "typeName": "Água", "amount": 50.00, "entryDate": "2026-01-10", "description": null }
  ],
  "page": 0,
  "size": 20,
  "totalItems": 1,
  "totalPages": 1
}
```

**Campos das respostas:** POST devolve 201; DELETE devolve 204, sem corpo. Só as listagens trazem o nome da entidade relacionada; POST, PUT e GET por id trazem apenas o id dela.

| Recurso | Campos | Só na listagem |
|---|---|---|
| Classificação de gasto | `id`, `name` | |
| Tipo de gasto | `id`, `name`, `classificationId` | `classificationName` |
| Tipo de receita | `id`, `name`, `nature` | |
| Gasto e receita | `id`, `typeId`, `amount`, `entryDate`, `description` | `typeName` |

**PUT substitui o registro inteiro:** um campo opcional não enviado é gravado como nulo.

**Erros:** no formato `ProblemDetail`, com a mensagem para o usuário em `detail`.

| Status | Quando |
|---|---|
| 400 | Campo ou filtro inválido, ou campo desconhecido no corpo |
| 401 | Não há sessão, ou e-mail e senha não conferem |
| 403 | Token CSRF ausente ou inválido |
| 404 | O registro da URL não existe ou é de outro usuário |
| 409 | Nome ou e-mail já cadastrado |
| 422 | A classificação ou o tipo informado não existe ou é de outro usuário |

Quando o erro 400 é de um campo, a resposta traz também a lista `errors`:

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Há campos inválidos.",
  "errors": [{ "field": "amount", "message": "deve ser maior que 0" }]
}
```

### 3.2 Exemplos

Criação de gasto (`entryDate`, `description` e `recurrenceCount` são opcionais):

```json
{
  "typeId": 4,
  "amount": 50.00,
  "entryDate": "2026-01-10",
  "description": "Estimativa da conta de água",
  "recurrenceCount": 12
}
```

Relatório (`monthlyAmounts` tem sempre 12 posições, de janeiro a dezembro; aqui está abreviado):

```json
{
  "year": 2026,
  "rows": [
    { "typeId": 9, "typeName": "Mercado", "monthlyAmounts": [1000.00, 0], "total": 1450.00 }
  ],
  "incomeTotals": { "monthlyAmounts": [], "total": 0 },
  "expenseTotals": { "monthlyAmounts": [], "total": 0 },
  "balance": { "monthlyAmounts": [], "total": 0 }
}
```

### 3.3 Usuário e sessão

| Método | Caminho | Público | Observação |
|---|---|---|---|
| POST | `/api/auth/register` | Sim | JSON com `name`, `email` e `password`. 201 com `name` e `email`; 409 se o e-mail já existe. Não faz login |
| POST | `/api/auth/login` | Sim | Formulário (`application/x-www-form-urlencoded`) com `email` e `password`. 204 ou 401 |
| POST | `/api/auth/logout` | Não | 204; 401 se não há sessão |
| GET | `/api/auth/me` | Não | `name` e `email` do usuário da sessão |

Também são públicos `/actuator/health` e, por ser uso local, o Swagger. Todo o resto responde **401** sem sessão, nunca um redirecionamento para página HTML.

**CSRF:** POST, PUT e DELETE exigem o token, inclusive no cadastro e no login. O backend entrega o cookie `XSRF-TOKEN` em qualquer resposta, mesmo 401, e o cliente o devolve no header `X-XSRF-TOKEN`. Sem ele, 403, mesmo que também falte a sessão.

**Demais endpoints:** consideram só os dados do usuário da sessão. Caminhos, filtros, corpos e respostas **não mudam** e não têm `userId`. Como campo desconhecido no corpo já é erro, enviar `userId` responde 400.

## 4. Massa de teste do relatório

Dados fictícios que cobrem soma no mesmo mês, tipo usado só em parte do ano, saldo negativo e virada de ano.

| Lançamento | Tipo | Data | Valor |
|---|---|---|---:|
| Gasto | Água | 10/01/2026 | 100,00 |
| Gasto | Mercado | 05/01/2026 | 500,50 |
| Gasto | Mercado | 15/01/2026 | 300,25 |
| Gasto | Mercado | 31/01/2026 | 199,25 |
| Gasto | Parcela do carro | 20/01/2026 | 900,00 |
| Gasto | Parcela do carro | 20/02/2026 | 900,00 |
| Gasto | Mercado | 31/12/2026 | 450,00 |
| Gasto | Água | 01/01/2027 | 80,00 |
| Receita | Salário | 05/01/2026 | 3.000,00 |
| Receita | Salário | 05/02/2026 | 800,00 |

Resultado esperado para 2026 (os demais meses são zero):

| | jan | fev | dez | Total |
|---|---:|---:|---:|---:|
| Água | 100,00 | 0,00 | 0,00 | 100,00 |
| Mercado | 1.000,00 | 0,00 | 450,00 | 1.450,00 |
| Parcela do carro | 900,00 | 900,00 | 0,00 | 1.800,00 |
| Total de receitas | 3.000,00 | 800,00 | 0,00 | 3.800,00 |
| Total de gastos | 2.000,00 | 900,00 | 450,00 | 3.350,00 |
| **Saldo** | **1.000,00** | **−100,00** | **−450,00** | **450,00** |

Em 2027, só Água em janeiro (80,00), com saldo de −80,00.

## 5. Fora do escopo

Login com Google, área administrativa, perfis, compartilhamento entre usuários, recuperação de senha, confirmação de e-mail, edição ou exclusão da conta, criptografia dos dados, exclusão ou inativação de classificações e tipos, situação pago/pendente, importação de planilha, edição ou exclusão em lote de recorrências, gráficos e exportação.

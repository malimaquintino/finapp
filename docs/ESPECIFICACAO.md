# Especificação

Itens marcados com **[decisão]** não estavam no pedido original. São a opção mais simples para cada lacuna; altere aqui antes de rodar a fase correspondente.

## 1. Regras de negócio

### 1.1 Classificação de gasto

Tag livre criada pelo usuário: "Fixo", "Desnecessário" etc.

- Criar, listar e editar o nome.
- **Não pode ser excluída.** Não existe endpoint DELETE nem botão de excluir.
- Nome obrigatório, até 60 caracteres, único sem diferenciar maiúsculas. **[decisão]**
- Espaços no início e no fim do nome são removidos, aqui e nos tipos de gasto e de receita. **[decisão]**

### 1.2 Tipo de gasto

Ex.: Água, Luz, Mercado, Financiamento do carro.

- Nome obrigatório (até 80 caracteres) e classificação opcional.
- Pode ser editado, inclusive trocar ou remover a classificação. Editar sem informar a classificação a remove. **[decisão]**
- **Não pode ser excluído.** Não existe endpoint DELETE nem botão de excluir. Um tipo que deixou de fazer sentido continua cadastrado, e o histórico dele fica sempre disponível.
- Nome único, sem diferenciar maiúsculas. **[decisão]**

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
- Nome único, sem diferenciar maiúsculas. **[decisão]**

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

### 1.8 Acesso

POC de uso pessoal e local, **sem login**. Por isso as portas do Docker ficam presas a `127.0.0.1`. Não publique na internet sem antes adicionar autenticação.

## 2. Modelo de dados

Tabelas e colunas em **inglês**. `FK` indica chave estrangeira **no banco**. Nas classes Java, cada uma é só um campo `Long` com o id, sem relacionamento JPA.

### 2.1 Glossário

As regras deste documento estão em português; o código usa **sempre** estes nomes.

| Regra de negócio | Classe | Tabela |
|---|---|---|
| Classificação de gasto | `ExpenseClassification` | `expense_classification` |
| Tipo de gasto | `ExpenseType` | `expense_type` |
| Gasto | `Expense` | `expense` |
| Tipo de receita | `IncomeType` | `income_type` |
| Receita | `Income` | `income` |

| Termo | Nome no código |
|---|---|
| Nome, valor, descrição | `name`, `amount`, `description` |
| Data do lançamento | `entryDate` |
| Natureza: fixo, variável | `IncomeNature`: `FIXED`, `VARIABLE` |
| Quantidade de vezes da recorrência (só no request de criação) | `recurrenceCount` |
| Criado em | `createdAt` |
| Relatório anual, saldo | `AnnualReport`, `balance` |

### 2.2 Tabelas

```
expense_classification
  id          bigint identity PK
  name        varchar(60)  not null   -- único em lower(name)
  created_at  timestamptz  not null

expense_type
  id                 bigint identity PK
  name               varchar(80) not null  -- único em lower(name)
  classification_id  bigint null FK expense_classification
  created_at         timestamptz not null

expense
  id                  bigint identity PK
  expense_type_id     bigint not null FK expense_type
  amount              numeric(15,2) not null check (amount > 0)
  entry_date          date not null
  description         varchar(255) null
  created_at          timestamptz not null
  -- índices: (entry_date), (expense_type_id, entry_date)

income_type
  id          bigint identity PK
  name        varchar(80) not null       -- único em lower(name)
  nature      varchar(10) null check (nature in ('FIXED','VARIABLE'))
  created_at  timestamptz not null

income
  -- igual a expense, com income_type_id no lugar de expense_type_id
```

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
| 404 | O registro da URL não existe |
| 409 | Nome já cadastrado |
| 422 | A classificação ou o tipo informado não existe |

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

Login, exclusão ou inativação de classificações e tipos, situação pago/pendente, importação de planilha, edição ou exclusão em lote de recorrências, gráficos e exportação.

# Controle de Gastos

Sistema pessoal de controle financeiro: lançamento de gastos e receitas, avulsos ou recorrentes, e um relatório anual por mês com totais e saldo.

> **Atenção:** é uma POC para uso local. As portas ficam presas a `127.0.0.1`, ou seja, só esta máquina acessa o sistema. O que falta para publicar na internet está na seção 1.8 da [especificação](docs/ESPECIFICACAO.md).

> **Em andamento:** o backend já exige login, mas as telas ainda não têm a entrada de usuário (fase L4). Até lá, elas mostram erro; use o Swagger ou o Postman. Os dados também ainda não são separados por usuário (fase L2).

## Requisitos

- Docker com Docker Compose.
- Para desenvolver ou executar os testes: Java 25 e Node.js 20.19 ou mais novo.

## Como subir

Há dois modos. Os dois usam o mesmo banco e a porta 8080, então **não rode o backend nos dois ao mesmo tempo**.

### Tudo no Docker

Para usar o sistema. Não precisa de Java nem de Node.js instalados.

```bash
docker compose up -d --build
```

Abra <http://localhost:3000>. O backend leva alguns segundos para iniciar; até lá, a tela avisa que não conseguiu falar com o servidor.

Use o `--build` na primeira vez e sempre que o código mudar.

### Só o banco no Docker

Para desenvolver. O backend roda em um terminal (ou na IDE):

```bash
docker compose up -d db
cd backend
./gradlew bootRun
```

E o frontend em outro:

```bash
cd frontend
npm install   # só na primeira vez, ou quando o package.json mudar
npm run dev
```

Abra <http://localhost:5173>. A tela se atualiza sozinha quando você salva um arquivo do frontend.

Se o backend estiver rodando no Docker, pare-o antes, na raiz do projeto: `docker compose stop backend`.

### Conferir se o backend está no ar

```bash
curl http://localhost:8080/actuator/health
```

A resposta deve trazer `"status":"UP"`. Se não trouxer, veja o log com `docker compose logs backend`.

## Como parar

```bash
docker compose down
```

Os dados ficam guardados em um volume do Docker e continuam lá quando você subir de novo.

> **Cuidado:** `docker compose down -v` apaga o volume e **todos os dados**.

## Backup do banco

Os comandos valem para os dois modos e são executados na raiz do projeto, com o banco no ar. Se você mudou o usuário ou o nome do banco no `.env`, troque os dois `finapp`.

**Fazer o backup:** cria um arquivo `.sql` com a data de hoje. Guarde-o fora desta máquina.

```bash
docker compose exec -T db pg_dump -U finapp -d finapp --clean --if-exists > backup-$(date +%F).sql
```

**Restaurar:** troque o nome do arquivo pelo do seu backup.

> **Cuidado:** a restauração **substitui todos os dados atuais** pelos do arquivo.

```bash
docker compose stop backend
docker compose exec -T db psql -U finapp -d finapp --single-transaction -v ON_ERROR_STOP=1 < backup-2026-12-30.sql
docker compose up -d
```

Se algo der errado no meio, nada é alterado. No modo de desenvolvimento, pare e inicie o backend pelo terminal em vez de usar o primeiro e o último comando.

## Configuração (opcional)

Os valores padrão já funcionam. Para mudar portas, usuário ou senha, copie o arquivo de exemplo e edite:

```bash
cp .env.example .env
```

| Variável | Para que serve | Padrão |
|---|---|---|
| `DB_PORT` | Porta do banco nesta máquina | `5432` |
| `DB_NAME` | Nome do banco | `finapp` |
| `DB_USERNAME` | Usuário do banco | `finapp` |
| `DB_PASSWORD` | Senha do banco | `finapp` |
| `BACKEND_PORT` | Porta do backend quando roda no Docker | `8080` |
| `FRONTEND_PORT` | Porta da tela quando roda no Docker | `3000` |

Nome, usuário e senha só valem na **primeira** vez que o banco é criado. Mudá-los depois no `.env` não altera um banco existente.

## Usar a API

- **Swagger UI:** <http://localhost:8080/swagger-ui/index.html>, com todos os endpoints e a opção de testá-los no navegador.
- **Postman:** importe `backend/finapp.postman_collection.json`. As requisições de criação guardam o id para as seguintes.

Os dois já enviam o token CSRF sozinhos. Antes de usar os demais endpoints:

1. **Cadastre-se** (só na primeira vez): `POST /api/auth/register`, com nome, e-mail e senha de ao menos 8 caracteres.
2. **Entre:** `POST /api/auth/login`, com e-mail e senha. A resposta é 204, sem corpo.

No Swagger, os dois ficam no grupo `auth-controller`. No Postman, ficam na pasta *User and session*, e o e-mail e a senha são variáveis da coleção.

A sessão expira após 8 horas sem uso ou quando o backend é reiniciado. Nesse caso, a API responde 401: basta entrar de novo.

## Testes

```bash
cd backend
./gradlew build
```

Exige o Docker rodando: parte dos testes sobe um PostgreSQL temporário, separado do seu banco.

```bash
cd frontend
npm run lint && npm test && npm run build
```

Não precisa do backend: os testes usam respostas simuladas.

## O frontend para quem vem do backend

O frontend é um programa em TypeScript que roda no navegador. Ele não acessa o banco: só chama a API, como o Postman faz.

| No frontend | Equivale, no backend, a |
|---|---|
| `package.json` e `package-lock.json` | `build.gradle`: dependências e comandos |
| `src/main.tsx` | A classe com o `main` |
| `src/routes/routes.tsx` | Os `@RequestMapping`: qual tela responde a cada endereço |
| Componente (`.tsx`) | Uma função que recebe parâmetros (*props*) e devolve um pedaço da tela |
| `src/features/` | Os pacotes por contexto: `expenses`, `report` etc. |
| `api.ts` de cada feature | Um cliente da API, com os DTOs (`interface`) |
| Esquema do Zod (`z.object`) | Bean Validation no `Request` |
| `src/lib/` | O pacote `shared`: chamadas HTTP, datas e valores |
| `*.test.ts` e `*.test.tsx` | Os testes do JUnit, ao lado do arquivo testado |

**Onde fica cada coisa**

- `components/layout`: o menu lateral e a moldura das telas.
- `components/entries`: a tela de lançamentos. Gastos e receitas têm as mesmas regras e usam a mesma tela; cada feature só informa os textos e o endereço da API.
- `components/CatalogPage.tsx`: a lista dos cadastros (classificações e tipos).
- `components/ui`: botões, campos e janelas do shadcn/ui, copiados para o projeto. Raramente precisam mudar.
- `index.css`: as cores do modo claro e do modo escuro.

**O caminho de um gasto novo**

1. `EntryForm` mostra o formulário. Ao salvar, o Zod valida e converte `1.215,50` em `1215.50`.
2. `entryApi.ts` envia o POST por `lib/api.ts`. Se o backend recusar, a mensagem dele aparece no formulário.
3. Se der certo, o TanStack Query, que guarda em memória as respostas da API (como um `@Cacheable`), descarta o que tinha e busca de novo. Por isso a lista e o relatório se atualizam sozinhos.

O navegador chama sempre `/api` no mesmo endereço da tela. Quem repassa ao backend é o Vite, no desenvolvimento, ou o nginx, no Docker. Assim não é preciso configurar CORS.

## Documentação

- [Especificação](docs/ESPECIFICACAO.md): regras de negócio, modelo de dados e API.
- [Fases](docs/FASES.md): etapas do desenvolvimento.

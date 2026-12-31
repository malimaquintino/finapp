# Controle de Gastos

Sistema pessoal de controle financeiro: lançamento de gastos e receitas, avulsos ou recorrentes, e um relatório anual por mês com totais e saldo.

> **Atenção:** é uma POC para uso local e **não tem login**. As portas ficam presas a `127.0.0.1`, ou seja, só esta máquina acessa o sistema. Não publique na internet sem antes adicionar autenticação.

Por enquanto existe só o backend. O frontend será criado nas próximas fases.

## Requisitos

- Docker com Docker Compose.
- Java 25, apenas para rodar o backend fora do Docker ou executar os testes.

## Como subir

Há dois modos. Os dois usam o mesmo banco e a porta 8080, então **não rode o backend nos dois ao mesmo tempo**.

### Tudo no Docker: banco e backend

Para usar o sistema. Não precisa de Java instalado.

```bash
docker compose up -d --build
```

O backend só inicia depois que o banco está pronto. Use o `--build` na primeira vez e sempre que o código mudar.

### Só o banco no Docker, backend pelo Gradle

Para desenvolver, com o backend rodando no terminal ou na IDE.

```bash
docker compose up -d db
cd backend
./gradlew bootRun
```

Se o backend estiver rodando no Docker, pare-o antes, na raiz do projeto: `docker compose stop backend`.

### Conferir se está no ar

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

Nome, usuário e senha só valem na **primeira** vez que o banco é criado. Mudá-los depois no `.env` não altera um banco existente.

## Usar a API

- **Swagger UI:** <http://localhost:8080/swagger-ui/index.html>, com todos os endpoints e a opção de testá-los no navegador.
- **Postman:** importe `backend/finapp.postman_collection.json`. As requisições de criação guardam o id para as seguintes.

## Testes

```bash
cd backend
./gradlew build
```

Exige o Docker rodando: parte dos testes sobe um PostgreSQL temporário, separado do seu banco.

## Documentação

- [Especificação](docs/ESPECIFICACAO.md): regras de negócio, modelo de dados e API.
- [Fases](docs/FASES.md): etapas do desenvolvimento.

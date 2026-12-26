# finapp

Sistema de controle financeiro pessoal: gastos, receitas, recorrências mensais e relatórios financeiros.
Inicialmente utilizado por um único usuário, sem autenticação.

## Stack de tecnologia

- Java 25
- Spring Boot 4.2
- PostgreSQL 18
- Spring Data JPA e Hibernate
- Flyway
- JUnit 6 e Mockito
- Testcontainers (testes de integração)
- Gradle

## Arquitetura

- Utilizar monólito modular. Não utilizar microsserviços.
- Organizar o backend por contextos de negócio.
- Cada contexto deve possuir seus próprios controllers, services, repositories, entities e DTOs.
- Não permitir acesso direto ao repository de outro contexto.
- Não utilizar `@OneToMany` ou `@ManyToMany`.
- Utilizar relacionamentos por IDs.
- Não implementar regras de negócio nos controllers.
- Utilizar DTOs para entrada e saída da API.

## Banco de dados

- PostgreSQL.
- Utilizar UUID como identificador.
- Utilizar `BigDecimal` para valores financeiros.
- Utilizar Flyway para migrations.
- Não utilizar `ddl-auto=create` ou `ddl-auto=update`.
- Preservar registros históricos.
- Utilizar transações quando necessário.


## Estrutura de pacotes

Estrutura de referência: mostra o padrão a seguir e pode ser ajustada conforme o desenvolvimento, com aprovação do usuário.

```text
src/main/java/quintino/finapp
│
├── FinappApplication.java
│
├── shared/
│   ├── config/
│   ├── exception/
│   ├── response/
│   └── util/
│
├── expenseclassification/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
├── incomeclassification/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
├── expensetype/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
├── expense/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
├── incometype/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
├── income/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
└── report/
    ├── controller/
    ├── service/
    ├── repository/
    └── dto/
```

## Regras de negócio

### Usuários

- Apenas um usuário.
- Não implementar autenticação.
- Não implementar autorização.
- Não criar entidades de usuários.

### Classificações

- Classificações de gastos e receitas são independentes.
- Não permitir exclusão.
- Permitir edição.

### Tipos de gastos e receitas

- Classificação opcional.
- Permitir desativação.
- Não excluir fisicamente.
- Preservar histórico.

### Lançamentos

- Permitir datas atuais, passadas e futuras.
- Data atual como padrão.
- Permitir edição individual.
- Permitir exclusão individual.

### Recorrências

- Somente periodicidade mensal.
- Quantidade de ocorrências configurável.
- Gerar registros individuais.
- Cada ocorrência deve possuir seu próprio identificador.
- Todas as ocorrências compartilham um identificador de recorrência.
- Edição individual não altera outras ocorrências.
- Exclusão individual não altera outras ocorrências.
- Tratar corretamente meses com diferentes quantidades de dias.

### Relatórios

- Consolidar gastos por tipo e mês.
- Consolidar receitas por mês.
- Permitir filtro por ano.
- Mostrar lançamentos passados e futuros.
- Calcular saldo mensal como receitas menos gastos.
- Permitir saldo negativo.

## Qualidade

- Criar testes unitários para regras de negócio.
- Criar testes de integração para persistência e API.
- Não considerar uma funcionalidade concluída sem testes passando.
- Documentar decisões arquiteturais.
- Evitar dependências desnecessárias.
- Priorizar código simples, legível e de fácil manutenção.

## Processo de desenvolvimento

- Seguir rigorosamente o roadmap documentado em `docs/project/roadmap.md`.
- Desenvolver uma fase por vez.
- Não antecipar funcionalidades de fases futuras.
- Antes de implementar qualquer fase, apresentar requisitos, design e plano de implementação.
- Aguardar aprovação explícita antes de implementar.
- Executar uma tarefa por vez.
- Ao finalizar cada tarefa, apresentar arquivos criados ou alterados e testes executados.
- Não avançar para a próxima tarefa sem permitir a revisão.
- Não modificar decisões arquiteturais aprovadas sem apresentar justificativa e solicitar aprovação.

## Controle de alterações

- Não sobrescrever arquivos existentes sem necessidade.
- Não remover funcionalidades já implementadas.
- Não alterar contratos de API aprovados sem justificativa.
- Manter o projeto compilável ao final de cada etapa.
- Informar qualquer problema encontrado antes de tentar contorná-lo com mudanças arquiteturais.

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


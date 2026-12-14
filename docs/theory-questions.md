# Theory questions

## 1. How is the Repository pattern implemented in this project?

The Repository pattern gives business logic a collection of domain objects and hides how they are
stored. Here it is implemented in three pieces, using the `orders` module as an example:

| Piece | Layer | Responsibility |
|---|---|---|
| `OrderRepositoryPort` | `application/port/out` | Interface with the operations the use case needs, expressed in domain objects |
| `OrderPersistenceAdapter` | `infrastructure/persistence` | Implements the port and translates between `Order` and `OrderJpaEntity` |
| `OrderJpaRepository` | `infrastructure/persistence` | Spring Data JPA interface that runs the queries |

```text
OrderService ──> OrderRepositoryPort <── OrderPersistenceAdapter ──> OrderJpaRepository ──> PostgreSQL
 (use case)          (contract)               (translation)            (Spring Data)
```

Decisions and reasons:

- **The use case knows nothing about JPA.** `OrderService` depends only on the port, so its unit
  tests use a mock and need no database.
- **The domain model has no persistence annotations.** The JPA entity is a separate class. The cost
  is writing the mapping; the benefit is that business rules do not change when the table does.
- **The port exposes business operations, not a generic CRUD.** For example, `findByIdAndUserId`
  means that looking up an order requires saying who it belongs to.
- **Inheritance lives in persistence.** Each module has its own `@MappedSuperclass` with identifier,
  timestamps and version.
- **ArchUnit verifies the boundaries**, so the separation does not depend on individual discipline.

Not everything goes through the ORM. Stock deduction is a conditional `UPDATE` in native SQL,
because reading, calculating and saving would allow overselling under simultaneous purchases. It
stays behind the repository port, so the use case is unaware of it.

## 2. What are the differences between JPA and Hibernate, and when would you use each?

**JPA** (now Jakarta Persistence) is a specification: it defines annotations (`@Entity`, `@Id`,
`@OneToMany`), the `EntityManager` interface and the JPQL query language. On its own it runs nothing.

**Hibernate** is an implementation of that specification. It also offers features of its own that the
standard does not cover, such as `@BatchSize` or its `Session` API.

They are not competing alternatives. The usual approach is to code against JPA and let Hibernate do
the work, and the real decision is when to step outside the standard:

| Situation | What to use |
|---|---|
| Entity mapping, relationships, CRUD and ordinary queries | JPA: it is portable and familiar to any Java developer |
| Performance or mapping problems the standard does not solve | The Hibernate extension, only where needed |
| Atomic operations or database-specific functions | Native SQL |

In this project:

- Mapping uses `jakarta.persistence` annotations, and repositories use Spring Data JPA, which is a
  Spring layer on top of JPA and not part of the specification.
- Product search with optional filters uses `Specification`.
- The only Hibernate extension is `@BatchSize` on the items of an order, so that listing the history
  does not run one query per order (the N+1 problem).
- Stock deduction and restocking use native PostgreSQL SQL.

## 3. What advantages does React offer over other frontend frameworks?

Strictly speaking, React is a library for building interfaces, not a complete framework: it does not
dictate how to route or how to fetch data.

- **Declarative UI.** You describe what to show for a given state and React updates the DOM. There is
  less code manipulating the page by hand.
- **Composable components.** In this project, the quantity control is the same in the catalog and in
  the cart.
- **One-way data flow.** Data goes down through props, which makes it easy to trace where each value
  comes from.
- **JSX is JavaScript.** Conditions, lists and TypeScript types work without a separate template
  language.
- **Ecosystem and job market.** There are mature libraries for almost everything and developers are
  easy to find.
- **Freedom of choice.** Here: React Router, Redux Toolkit with RTK Query, React Hook Form, Zod and
  Tailwind.

Compared with other options:

- **Angular** ships with a router, forms, HTTP client and dependency injection. It gives more
  uniformity in large teams, in exchange for more concepts to learn.
- **Vue** has a gentle learning curve and official libraries for routing and state management. Its
  ecosystem and job market are smaller than React's.

React's freedom is also its main drawback: the team has to choose the pieces, agree on conventions
and maintain those dependencies.

## 4. How would you organize 2 days to deliver this assignment?

About 16 hours of work, with the rule of always having a complete flow working before polishing. The
evaluation weighs backend 40 %, frontend 40 %, and documentation and theory 20 %.

**Day 1: backend**

| Hours | Work |
|---|---|
| 1 | Read the assignment, define the data model, the modules and the API contract |
| 1 | Project structure, PostgreSQL with Docker and migrations |
| 2 | Registration, login and authorization with JWT |
| 2 | Products: CRUD and filtered search |
| 2 | Orders: transactional creation and history, without selling more than the stock |

**Day 2: frontend and delivery**

| Hours | Work |
|---|---|
| 4 | Required screens: login, registration, catalog, detail, cart and history |
| 1 | Loading and error states, validation and responsive design |
| 2 | Complete the tests until coverage exceeds 80 % |
| 1 | README, API documentation, theory answers and screenshots |

Criteria:

- Tests for the critical rules (authorization, stock, orders) are written along with the code, not on
  the second day.
- Small commits throughout the whole job.
- If time runs short, extras are cut first (visual refinement, demo data, features nobody asked for).
  Security, order integrity and the instructions to run the project are not cut.

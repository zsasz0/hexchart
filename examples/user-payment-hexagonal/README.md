# User + Payment — Two Hexagons (Modular Monolith)

A Java/Spring Boot REST project with **two independent hexagons in one application**:

- `modules.user` (provider) owns the User domain. It knows nothing about payments.
- `modules.payment` (consumer) owns the Payment domain and stores `userId` on each payment. Payment is the only owner of the user–payment association.
- Payment reaches User through two Payment-owned outbound ports: `UserReferencePort` ("does the user exist?") and `UserProfilePort` ("give me the user's name and email"). One Payment-side ACL adapter implements both by calling User's public `GetUserPort` in-process.
- `main/CompositionRoot` creates every adapter and service and wires the modules together.

It follows Guide 1 (one hexagon) and Guide 2 (modular monolith add-on). Guide 3's microservice version of the same example is in `user-payment-hexagonal_Addon_microservices`; the Payment core and ports are the same in both.

## Requirements

- JDK 17 or newer, Maven 3.6.3 or newer
- Spring Boot 3.5.x (see `pom.xml`)

## Run

```bash
mvn spring-boot:run
```

or `mvn clean package && java -jar target/user-payment-hexagonal-1.0.0.jar`. The API starts at `http://localhost:8080`.

## API

| Call | Result |
|---|---|
| `POST /api/users` `{"name","email"}` | 201 + user (`id`, `name`, `email`) |
| `GET /api/users/{userId}` | 200 or 404 |
| `POST /api/users/{userId}/payments` `{"amount","description"}` | 201, 404 `USER_NOT_FOUND`, 503 `USER_LOOKUP_UNAVAILABLE`, 400 |
| `GET /api/users/{userId}/payments` | 200 (empty list if none) |
| `GET /api/users/{userId}/payments/monthly?month=yyyy-MM` | 200 user + that month's payments + total (month optional, default current); 404 `USER_NOT_FOUND`, 503 `USER_LOOKUP_UNAVAILABLE`, 400 |
| `GET /api/payments/{paymentId}` | 200 or 404 |

Flow of `POST /api/users/{userId}/payments`:
`PaymentController` → `CreatePaymentPort` → `PaymentService` → `UserReferencePort` → `UserAclAdapter` → User's `GetUserPort` → `UserService`. The payment is then saved through `PaymentStorePort`. No HTTP call happens between the modules.

## Design decisions

**Payment owns the association.** User stores no payment IDs and Payment writes nothing into User. There is therefore only one write per request: no cross-module transaction, no compensation code, no lost-update risk on a shared list. To show a user's payments, call Payment (`GET /api/users/{id}/payments`). The combined "user with this month's payments" view is built by Payment itself (see below), because Payment is the consumer that already depends on User through its own ports; User still knows nothing about payments.

**The port can report failure.** `UserReferencePort.checkUser` returns `EXISTS | NOT_FOUND | UNAVAILABLE`. In-process the ACL absorbs any technical exception into `UNAVAILABLE`. When User becomes a separate service, only the adapter changes (see the microservices project).

**A user with this month's payments.** Payment owns this view, because it is Payment's data (the payments) enriched with a little User data. `UserPaymentsService` asks `UserProfilePort` for the user, reads its own payments, keeps the ones in the month (UTC, via an injected `Clock`), and returns `UserMonthlyPayments`. The ACL maps User's `User` straight into Payment's `UserSummary`. **There is no DTO between the modules**: both run in one process, so there is no wire format to describe (Guide 2 section 9). The only new DTO is `UserPaymentsResponse`, at the REST edge. In the microservices project the same core sits behind an HTTP client that does need a private DTO.

**Immutable provider types.** `User` is a record, so the ACL cannot change User state through the port.

**Errors.** Each module has its own scoped `@RestControllerAdvice` and its own error body; no class outside the composition root knows both modules. Raw domain text is not sent to clients.

### Who owns which port

| Port | Owner | Implemented by / used by |
|---|---|---|
| `CreateUserPort`, `GetUserPort` | User | `UserService`; called by `UserController` (and `GetUserPort` by the Payment ACL) |
| `UserStorePort` | User | `UserJpaAdapter` |
| `CreatePaymentPort`, `GetPaymentPort`, `GetPaymentsForUserPort` | Payment | `PaymentService`; called by `PaymentController` |
| `PaymentStorePort` | Payment | `PaymentJpaAdapter` |
| `GetUserMonthlyPaymentsPort` | Payment | `UserPaymentsService`; called by `UserPaymentsController` |
| `UserReferencePort` | Payment | `UserAclAdapter`; called by `PaymentService` |
| `UserProfilePort` | Payment | `UserAclAdapter`; called by `UserPaymentsService` |

## Database

In-memory H2 (data disappears on stop). Console: `http://localhost:8080/h2-console`, JDBC URL `jdbc:h2:mem:hexagonaldb`, user `sa`, empty password. Each module has its own table; there is no foreign key or JPA relationship between them.

## Tests

```bash
mvn test
```

- Core tests with fake outbound ports: `PaymentServiceTest`, `UserPaymentsServiceTest` (month boundaries, total, unknown/unavailable user), `UserServiceTest`, `PaymentTest` (no Spring, no database).
- ACL test: `UserAclAdapterTest` (exists, not found, provider failure → unavailable; `findUser` maps `User` to `UserSummary`).
- Mapper test: `PaymentJpaMapperTest`.
- Driving-adapter tests: `PaymentControllerTest`, `UserPaymentsControllerTest` (MockMvc, real controller and advice, fake core).
- Architecture rules (`ModuleBoundariesTest`, ArchUnit): User imports neither Payment nor `main`; only the ACL package of Payment may import User; both cores are free of Spring/Jakarta types and never import adapters; the module graph has no cycles.

## Package map

```text
com.example.hexagonal
├── modules
│   ├── user
│   │   ├── domain, application, in_ports, out_ports
│   │   └── adapters
│   │       ├── inbound/rest   (controller, advice, dto)
│   │       └── outbound/jpa   (adapter, entity, mapper, repository)
│   └── payment
│       ├── domain, application, in_ports, out_ports
│       └── adapters
│           ├── inbound/rest
│           └── outbound
│               ├── jpa
│               └── useracl    (ACL: the only package that imports User)
└── main
    └── CompositionRoot.java
```

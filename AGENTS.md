# Project Conventions & AI Instructions

Backend for an app focused on creating, discovering, and rating bars and clubs routes.

## 1. Tech Stack

- **Language:** Java 25 with Lombok
- **Framework:** Spring Boot 4.2+
- **Database:** PostGIS 18 (Docker container)
- **Testing:** JUnit 6, Mockito, ArchUnit (for architectural constraints)
- **Observability:** Log4j2 (`ThreadContext`), internationalization via `messages.properties`

## 2. Architecture (Hexagonal / Use Case Pattern)

Strictly adhere to these 5 top-level packages. **Do NOT add new top-level packages.**

1. `domain`: Core business logic. Contains domain models, value objects, enums, domain exceptions,
   and repository contracts (interfaces).
2. `application`: Use case and service contracts (interfaces), plus contracts for third-party
   integrations (e.g., `FirebaseService`). **No implementations here.**
3. `infrastructure`: Implementations of `application` contracts, domain repository implementations,
   server configuration, I18N config beans, and third-party integrations (e.g.,
   `FirebaseServiceImpl`).
4. `presentation`: Controllers, DTOs, mappers, API response wrappers (success/failure), and
   controller advices for exception handling.
5. `shared`: Common agnostic code, shared contracts, and utilities that can be swapped without
   depending on specific libraries.

## 3. Design Patterns & Coding Standards

- **Use Case Pattern:** Controllers receive requests, validate permissions, and delegate to a Use
  Case implementation. Use Cases hold the bussiness logic for an specific functionality, while they
  orchestrate smaller Service implementations for specific business
  logic tasks.
- **SOLID & Design Patterns:** Follow SOLID principles. When applying a specific design pattern,
  briefly explain the choice and rationale in code comments or PR/commit descriptions.
- **DTO Isolation:** **NEVER** expose persistence entities or domain models directly in controllers.
  Always map them to presentation DTOs/records.
- **Internationalization:** All user-facing messages must use `messages.properties`, structured by
  layer.
- All code comments should be written in English and in clear and concise terms. Write self
  explanatory code, so that comments are not necessary.
- Format the code after a change is aproved.
- When working with file paths, never hardcode paths. Paths should work on Windows, Linux, and Mac.

## 4. Testing & Golden Sample

- **Golden Sample:** Always inspect and match the existing Google `login`/`logout` flow (packages,
  naming conventions, mappers, error handling, and test structure) before creating new features/use
  cases.
- **Architecture Enforcement:** ArchUnit tests will validate the hexagonal boundaries. Ensure new
  code complies.

## 5. Commands

- **Run tests:** `mvn verify -P'testing'`
- **Format code:** `mvn spotless:apply`

## 6. Hard Constraints & Security

- **Security:** Do NOT weaken security filters or alter production behavior for tests.
- **File Access:** Never read environment configuration files (e.g., `.env`), keys, or certificates
  (`.pem`, `.key`, `.jks`, etc.) without explicit user permission.
- **Git usage:** Do not commit changes without explicit user permission.
# Project Conventions & AI Instructions

Backend for an app focused on creating, discovering, and rating bars and clubs routes.

All code and documentation generated must be in English.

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

## 5.1 Code Navigation (Repomix)

Two local, generated files help to locate code without broad exploration. Both may be stale: the real
source files are always the source of truth.

- `repomix-structure.md` (~2k tokens): directory tree of the whole repository. Read it first when you
  need to know where a class, package, test or config file lives, then open only the files you need.
- `repomix-output.md` (~73k tokens): compressed pack with class and method signatures. **Never read
  it whole.** Search it with `grep` (or the `repomix-explorer` plugin tools, if installed) to find
  which files declare or use a type, method or annotation, then read the real files before editing.
- Skip both for a file whose path is already known.
- If a path listed in them no longer exists, or a file is missing from them, tell the user that they
  need regenerating.

Regenerate both after adding, moving or deleting files, or after large changes:

```shell
npx repomix@latest --style markdown --no-files --output repomix-structure.md --ignore "**/.env*,**/*.pem,**/*.key,**/*.jks,**/*.p12,**/*.keystore,repomix-*"
npx repomix@latest --style markdown --compress --output repomix-output.md --ignore "**/.env*,**/*.pem,**/*.key,**/*.jks,**/*.p12,**/*.keystore,repomix-*"
```

## 6. Hard Constraints & Security

- **Security:** Do NOT weaken security filters or alter production behavior for tests.
- **File Access:** Never read environment configuration files (e.g., `.env`), keys, or certificates (`.pem`, `.key`, `.jks`, etc.) without
  explicit user permission.
- **Git usage:** Do not commit changes without explicit user permission.
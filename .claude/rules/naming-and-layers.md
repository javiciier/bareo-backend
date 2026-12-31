# Naming & Layer Order

## Naming Convention

- Controller: `<Resource>Controller`.
- DTOs: `<Action><Resource>Request`, `<Resource>Response`. Both inside their corresponding package
  (request or response).
- Use case: `<Action><Resource>UseCase`.
- Service: `<Domain>Service`.
- Repository: `<Resource>Repository`.
- DTO Mappers: `<Resource>ResponseMapper` or `<Resource>RequestMapper`.
- Unit Tests: `<Class>UnitTest`.
- Integration Tests: `<Class>IntegrationTest`.

## Implementation Boundaries

- `domain` has zero Spring or `infrastructure` dependencies.
- Map domain errors to HTTP via `@ControllerAdvice` and `messages.properties`.
- Translation for exception messages in the .properties file should be mapped by the full class name
  of the exception (including packages).
- Controller tests should use utilities already generated for assertions (like checking status code
  and expected responses content) (see examples like
  GoogleLoginAuthenticationControllerIntegrationTest.class).

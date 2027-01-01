# Design

## Context

- The backend is hexagonal: contracts live in `application`, implementations in `infrastructure`,
  and HTTP concerns in `presentation`. The Google login flow is the reference for packages, naming,
  error handling and tests (see `AGENTS.md`).
- The only existing third-party integration is Firebase: `FirebaseService` (contract in
  `application/service/thirdparty`) and `FirebaseServiceImpl` / `FirebaseConfiguration`
  (in `infrastructure/thirdparty/firebase`, configuration disabled under the `testing` profile and
  replaced by mocks in tests).
- Domain errors extend `DomainException`, are translated by fully qualified class name from
  `l10n/messages_{en,es}.properties`, and are mapped to HTTP statuses in `DomainControllerAdvice`.
- The request locale is resolved from `Accept-Language` by `LocalizationConfiguration`
  (`en` and `es` supported, `en` by default).
- `WebSecurityConfiguration` denies any endpoint that is not explicitly registered.
- This project is only the backend. The client (the frontend that calls this backend, either a
  mobile or a web application, in a separate project) never calls
  Google directly: every lookup goes through this backend. See proposal.md for the Why, and the `place-search` spec
  for the required behavior.

## Goals / Non-Goals

**Goals:**

- One provider contract that hides Google behind domain types, so the route changes can reuse it
  (they will add "get place details by id").
- Google Places API (New) called through Google's official Java client library, with a
  server-side key and bounded timeouts. Future use cases will use more operations of this API,
  and the library gives them typed, maintained access to all of it.
- The city-membership rule enforced in our own code, so it can be unit tested without Google.

**Non-Goals:**

- Caching, request coalescing or retries.
- Session-based Autocomplete billing optimizations.
- Any persistence: no tables, entities or migrations in this change.

## Decisions

### 1. Domain read models for places

Add, in `domain`:

- `PlaceId` value object (non-blank string), next to the existing `UserId` pattern.
- `City` (`PlaceId id`, `String name`) and `Venue` (`PlaceId id`, `String name`,
  `String address`, `String cityName`, `BusinessStatus businessStatus`, `Set<VenueType> types`) in
  `domain/entity/place`. `types` holds the venue types of the place and is used only for filtering;
  it is not returned by the API.
- `VenueType` enum in `domain/shared/enums`: the food, drink and nightlife types Bareo accepts as
  venues. It knows nothing about Google: `GooglePlacesAdapter.toGoogleVenueType(VenueType)` holds
  the Google type of each constant in an exhaustive `switch`, and the adapter converts Google's
  place types to `VenueType` through it, dropping every other type (`point_of_interest`, `store`…).
- `BusinessStatus` enum (`OPERATIONAL`, `CLOSED_TEMPORARILY`, `CLOSED_PERMANENTLY`) in
  `domain/shared/enums`, plus `FUTURE_OPENING` for venues that have not opened yet. Those are
  filtered out by `PlaceService` (users build routes from venues they have visited), so the API
  only returns the other three. A venue without status is reported as `OPERATIONAL`.

These are plain read models, not persisted. `add-route-drafts` will add the persisted `Place`.

*Alternative considered:* returning Google's library types from the contract. Rejected because it
would leak the provider into `application` and into the route use cases.

### 2. Provider contract and Google implementation

- `application/service/thirdparty/google/GooglePlacesService` (named like `FirebaseService`) with:
  - `List<City> searchCities(String query, Locale language)`
  - `CityArea getCityArea(PlaceId cityId, Locale language)`: returns the `City`, whether the
    place is a city (`isCity`, true when Google types it as `locality`), and its viewport as a `GeoBounds` (south, west, north, east). Used to
    restrict and filter the venue search.
  - `List<Venue> searchVenues(String query, GeoBounds bounds, Locale language)`: `Venue.cityName`
    is the venue's `locality` address component, or empty if there is none.
- `CityArea` is added in `domain/entity/place` and `GeoBounds` in `domain/entity/place/vo`, so that
  the contract has no Google types. `GeoBounds` is not in `domain/shared/vo` because the ArchUnit
  rule that forbids `application` from depending on the top-level `shared` package matches any
  `..shared..` package, `domain.shared` included.
- `infrastructure/thirdparty/google/places/GooglePlacesServiceImpl` uses Google's official client
  library `com.google.maps:google-maps-places` (package `com.google.maps.places.v1`, class
  `PlacesClient`), which talks to Places API (New) over gRPC.
- The backend uses only the library's own API: `PlacesClient.searchText(SearchTextRequest)` and
  `PlacesClient.getPlace(GetPlaceRequest)`, with the library's request builders and `PlaceName`.
  It never builds HTTP or gRPC calls by hand.
- `GooglePlacesConfiguration` (`@Profile("!testing")`) builds the clients from `PlacesSettings`,
  closed on shutdown:
  - authentication with the API key (`setApiKey`), no Google Cloud service account;
  - a total timeout of 5 s per call and a single attempt, set through the library's retry
    settings, so a slow Google answer never blocks a request for long (retries stay a non-goal);
  - the field mask Google requires on every call, set through the library's settings
    (`setHeaderProvider(FixedHeaderProvider.create("x-goog-fieldmask", …))`). The mask is fixed per
    client, and search masks (`places.id,…`) and details masks (`id,…`) use different paths, so
    there are two clients: `googlePlacesSearchClient` (cities and venues searches, one mask with
    the fields of both) and `googlePlacesDetailsClient` (city lookup). All requested fields are in
    the same billing tier as the display name, which every call already needs;
  - settings bound from `bareo.google.places.*` through `@ConfigurationProperties`. The key comes
    from the environment variable `GOOGLE_PLACES_API_KEY` and is never hard-coded or logged.
- The library has its own model (`Place`, `Place.BusinessStatus`, `Viewport`, `LatLng`,
  `AddressComponent`, `LocalizedText`…). The backend works only with its own domain objects and
  value objects, so every conversion goes through an adapter, following `FirebaseAdapter`:
  - `infrastructure/thirdparty/google/places/adapter/GooglePlacesAdapter`, a class with static,
    null-safe methods and no state;
  - from the library to the domain: `toDomainCity(Place)`, `toDomainCityArea(Place)`,
    `toDomainVenue(Place)`, `toDomainBusinessStatus(Place.BusinessStatus)` and
    `toDomainGeoBounds(Viewport)`. Place ids are wrapped in `PlaceId`, and the city name of a venue
    is read from its `locality` address component;
  - from the domain to the library, for requests: `toGoogleRectangle(GeoBounds)`, used as the
    venue search's location restriction;
  - `GooglePlacesServiceImpl` only builds requests, calls `PlacesClient` and passes the responses
    to the adapter. No library type leaves `infrastructure/thirdparty/google`.

**Dependency management.** `google-maps-places` is a pre-1.0 library (0.77.0 at the time of
writing) and is not part of Google Cloud's `libraries-bom`. Its version is pinned in `pom.xml` as a
property. `firebase-admin` and `google-maps-places` share `gax`, `api-common`, `google-auth`, gRPC and
protobuf, and without alignment Maven mixed versions of them (for example two `google-auth`
modules at 1.57.0 and 1.61.0). `pom.xml` imports `com.google.cloud:libraries-bom` (26.97.0, the one
`google-maps-places` 0.77.0 was built with) in `dependencyManagement`, so all of them resolve to one
consistent set. Both versions are properties and must be updated together.

*Alternative considered:* Spring's `RestClient` against the REST endpoints. It needs no new
dependency and is easy to test with `MockRestServiceServer`, and it was enough for the three calls
of this change. Rejected because later use cases will use more of this API, and hand-written
DTOs and calls would grow with each one, while the library covers the whole API and is maintained
by Google.

### 3. Google operations used

| Need | Library call | Request | Field mask |
|---|---|---|---|
| City search | `searchText(SearchTextRequest)` | `textQuery`, `includedType=locality`, `strictTypeFiltering=true`, `languageCode`, `maxResultCount=10` | `places.id`, `places.displayName`, `places.types` |
| City lookup | `getPlace(GetPlaceRequest)` | `name=places/{id}`, `languageCode` | `id`, `displayName`, `types`, `viewport` |
| Venue search | `searchText(SearchTextRequest)` | `textQuery`, `locationRestriction.rectangle` = city viewport, `languageCode`, `maxResultCount=20` | `places.id`, `places.displayName`, `places.formattedAddress`, `places.addressComponents`, `places.businessStatus`, `places.types` |

The "Field mask" column is the part of the client's mask each call uses. In version 0.77.0 the result
limit is `maxResultCount` (there is no `pageSize`).

*Alternative considered:* Autocomplete (New) for city search. It is cheaper with session tokens,
but it adds session handling to the contract between the backend and the client. It can be swapped in later behind the same
contract.

### 4. City-membership and venue-type rules live in a service

`application/service/place/PlaceService` (implementation `infrastructure/service/place/
PlaceServiceImpl`) orchestrates the provider:

1. `getCityArea(cityId, language)`. If the place is not a city, throw
   `PlaceIsNotACityException`.
2. `searchVenues(query, area.bounds, language)`.
3. Keep only the venues whose `cityName` equals the city's display name, after
   normalization (trim, case-insensitive, accent-insensitive through `java.text.Normalizer`).
   Both names come from calls made with the **same** `languageCode`, so a city whose name changes
   between languages is always compared in one spelling. Venues without a city name are dropped.
4. Keep only the venues that have at least one `VenueType`.

The accepted venue types are the constants of the `VenueType` enum: `BAR`, `BAR_AND_GRILL`,
`BEER_GARDEN`, `BREWPUB`, `CAFE`, `COCKTAIL_BAR`, `COFFEE_SHOP`, `LOUNGE_BAR`, `NIGHT_CLUB`, `PUB`,
`RESTAURANT`, `SPORTS_BAR`, `WINE_BAR`. Their Google "Table A" place types are mapped only in
`GooglePlacesAdapter`, never derived from the constant names, so the domain does not depend on the
provider's naming.

*Alternative considered:* a list in `application.yaml`. Rejected: which places are venues is a
business rule, not deployment configuration, and an enum keeps it typed and in the domain.

*Alternative considered:* filtering in the Google request. Text Search (New) accepts only one
`includedType`, so a list of types cannot be sent in a single call. Filtering on the returned
`types` keeps one call and makes the rule testable without Google.

The viewport restriction narrows the search, and the locality filter is what actually decides
membership. The restriction alone is not enough, because a viewport is a rectangle that overlaps
neighbouring towns.

### 5. Use cases and web layer

- `SearchCitiesUseCase` and `SearchVenuesUseCase` in `application/usecase/place`, with
  `command`/`result` records, implemented in `infrastructure/usecase/place`, following
  `GoogleLoginUseCase`.
- `presentation/controller/rest/place/PlaceController` mapped to `/v1/places`:
  - `GET /cities?query=` returns `ApiResponse<List<CityResponse>>`
  - `GET ?cityPlaceId=&query=` returns `ApiResponse<List<VenueResponse>>`
  - Parameters are validated with `@NotBlank` and `@Size(min = 2, max = 100)` through Spring MVC's
    built-in method validation. `GenericControllerAdvice` maps the resulting
    `HandlerMethodValidationException` to 400, with one error detail per invalid parameter. A
    missing parameter keeps the existing `MissingServletRequestParameterException` handling. The
    `Locale` is injected by Spring from the existing `LocaleResolver`.
- DTOs `CityResponse` and `VenueResponse` in `presentation/dto/place/response`, mapped by
  `PlaceResponseMapper`.
- `WebSecurityConfiguration` registers `GET /v1/places/**` as `authenticated()`.

### 6. Errors

New domain exceptions in `domain/exception/place`, with messages in English and Spanish, mapped in
`DomainControllerAdvice`:

| Exception | When | HTTP |
|---|---|---|
Errors are handled like Firebase ones: `GooglePlacesServiceImpl` catches the library's exceptions
(subclasses of `com.google.api.gax.rpc.ApiException`) and translates them to domain exceptions.

| Exception | When | HTTP |
|---|---|---|
| `CityNotFoundException` | The library throws `NotFoundException` or `InvalidArgumentException` for the city id | 404 |
| `PlaceIsNotACityException` | The id exists but is not a city | 400 |
| `PlacesProviderUnavailableException` | Any other `ApiException` (`DeadlineExceededException`, `UnavailableException`, `InternalException`, `PermissionDeniedException`…) | 503 |

`PermissionDeniedException` / `UnauthenticatedException` (bad key) and `ResourceExhaustedException`
(quota) are reported to the user as "try again later", but they are logged at `ERROR`, because they
need operator action rather than a retry.

### 7. Tests

- `PlacesClient` mocks for the `testing` profile (`@EnableGooglePlacesMocking`, part of
  `@E2EIntegrationTest`), following `FirebaseMockingConfiguration`, which mocks the client and not
  the service. No test calls Google, and web tests also exercise the adapter and the city and
  venue-type filters.
- `PlacesClientMock` gathers everything about Google in tests, like `FirebaseAuthMock`: the mocked
  clients, methods to mock `searchText` / `getPlace`, the library objects they return (built from
  the expected domain models, e.g. `mockVenuePlace(Venue)`) and the library exceptions, mocked with
  Mockito (`mockApiException(NotFoundException.class)`). `TestPlaceDatasetGenerator` only holds
  domain models. No test depends on gRPC types.
- Unit tests:
  - `PlaceServiceImpl`: city filtering, accent and case normalization, venue without city,
    venue-type filtering, non-city id;
  - both use cases;
  - `GooglePlacesServiceImpl` with the `PlacesClientMock` clients: request built for each call,
    mapping, and the error-to-exception mapping (throwing each mocked library exception);
  - `GooglePlacesConfiguration`: API key, timeout and the field mask of each client.
- `PlaceControllerIntegrationTest` using the existing `TestRestClient` utilities: 200, empty list,
  400 validation, 400 non-city, 404, 503, 401.
- ArchUnit: the existing `HexagonalArchitectureTest` must keep passing. No rule changes are
  expected.

## Risks / Trade-offs

- **[Locality names differ between calls]** (for example, an official name and a traditional or translated one) →
  Mitigation: same `languageCode` on every call of a request, plus normalization. If mismatches
  appear in practice, compare on `addressComponents` of the city lookup instead of its display name.
- **[Some venues have no `locality` component]** → Mitigation: drop them and log at `DEBUG`. They
  would be rare in Spanish cities.
- **[Pre-1.0 library]**: `google-maps-places` is at version 0.x, so a minor update can change its
  API. Mitigation: the version is pinned and only `GooglePlacesServiceImpl`, the adapter and the
  configuration use it.
- **[Dependency conflicts with Firebase]**: both libraries depend on `gax`, gRPC and protobuf.
  Mitigation: check `mvn dependency:tree` when adding it, and align versions in
  `dependencyManagement` if needed.
- **[Cost]**: one venue search makes 2 Google calls (city lookup and search). This is acceptable
  for the MVP's low traffic. Mitigation later: caching the city lookup, which is out of scope here.
- **[Venue types]**: a venue that Google classifies under none of the accepted types is left out.
  Mitigation: a missing type is added as a new `VenueType` constant.
- **[Fewer results]**: the city and type filters run after Google returns at most 20 places, so
  a search can return fewer than 20 venues, or none, even if more exist. This is acceptable for
  name searches, which are usually specific; pagination is out of scope.
- **[Terms of service]**: only place ids may be stored (the spec forbids storing anything else).
  Google's terms exempt place ids from their caching limits, so they can be kept indefinitely and
  used to look a place up again. This change stores nothing. The client must show Google attribution.

## Migration Plan

1. Enable Places API (New) in the Google Cloud project and create a server key restricted to that
   API (and, if possible, to the server's IP).
2. Provide `GOOGLE_PLACES_API_KEY` in each environment: in development as a line of `.dev.env`
   (git-ignored, imported by `application-dev.yaml`), and in production as an environment
   variable. `application.yaml` reads it through the `${GOOGLE_PLACES_API_KEY}` placeholder, so
   both sources work. There is no database migration.
3. Rollback: remove the endpoints from the deployment. Nothing is persisted.

## Open Questions

- The exact Places API (New) SKU and price for each field mask. Check it before production and
  adjust the field masks if a field pushes a call into a more expensive tier.

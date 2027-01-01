# Tasks

## 1. Domain read models

- [x] 1.1 Add the `PlaceId` value object (non-blank string) in `domain`, following `UserId`, and verify
  `PlaceIdUnitTest` covers valid, blank and null ids
- [x] 1.2 Add the `GeoBounds` value object (south, west, north, east) in `domain/entity/place/vo` and verify
  `GeoBoundsUnitTest` rejects south > north and out-of-range coordinates
- [x] 1.3 Add the `BusinessStatus` enum in `domain/shared/enums` and verify the module compiles with `mvn compile`
- [x] 1.4 Add the `City`, `CityArea` and `Venue` read models in `domain/entity/place` (`Venue` includes
  `Set<VenueType> types`) and verify `HexagonalArchitectureTest` still passes

## 2. Domain exceptions and messages

- [x] 2.1 Add `CityNotFoundException`, `PlaceIsNotACityException` and `PlacesProviderUnavailableException` in
  `domain/exception/place`, extending `DomainException`, and verify the module compiles
- [x] 2.2 Add the English and Spanish messages for the three exceptions, keyed by fully qualified class name, in
  `messages_en.properties` and `messages_es.properties`, and verify both files have the same keys
- [x] 2.3 Map the three exceptions to 404, 400 and 503 in `DomainControllerAdvice` and verify the mapping compiles (web
  tests in group 7 assert the statuses)

## 3. Provider contract and configuration

- [x] 3.1 Add `com.google.maps:google-maps-places` to `pom.xml` with its version pinned in a property, and verify
  `mvn dependency:tree` shows a single version of `gax`, `gax-grpc`, `grpc-*` and `protobuf-java` (align them in
  `dependencyManagement` if not) and the Firebase tests still pass
- [x] 3.2 Add the `GooglePlacesService` contract in `application/service/thirdparty/google` with `searchCities`,
  `getCityArea` and `searchVenues`, and verify `HexagonalArchitectureTest` passes
- [x] 3.3 Add the `GooglePlacesProperties` `@ConfigurationProperties` class (`bareo.google.places.*`: API key, call
  timeout, venue types) and its entries in `application.yaml`, with the key read from `GOOGLE_PLACES_API_KEY`, and
  verify the application context starts under the `testing` profile
- [x] 3.4 Add `GooglePlacesConfiguration` (`@Profile("!testing")`) that builds a `PlacesClient` bean from
  `PlacesSettings` (API key, 5 s total timeout, a single attempt) and closes it on shutdown, and verify with a unit test
  that the settings are built from the properties without logging the key

## 4. Google Places implementation

- [x] 4.1 Add `GooglePlacesAdapter` in `infrastructure/thirdparty/google/places/adapter`, following `FirebaseAdapter`
  (static, null-safe methods: `toDomainCity`, `toDomainCityArea`, `toDomainVenue`, `toDomainBusinessStatus`,
  `toDomainGeoBounds` and `toGoogleRectangle`), and verify `GooglePlacesAdapterUnitTest` covers each method, a null
  input, a venue without a `locality` component and every business status
- [x] 4.2 Implement `searchCities` in `GooglePlacesServiceImpl` (`searchText` with `includedType=locality`,
  `strictTypeFiltering`, `languageCode` and the field mask header) and verify with a mocked `PlacesClient` the request,
  the field mask and the mapped result
- [x] 4.3 Implement `getCityArea` (`getPlace` with viewport and types in the field mask) and verify with a mocked
  `PlacesClient` the mapping and that an `ApiException` with `NOT_FOUND` or `INVALID_ARGUMENT` becomes
  `CityNotFoundException`
- [x] 4.4 Implement `searchVenues` (`searchText` with `locationRestriction.rectangle`, `pageSize=20`, field mask
  including `types` and `addressComponents`) and verify with a mocked `PlacesClient` the request and mapped result
- [x] 4.5 Map `ApiException` with `DEADLINE_EXCEEDED`, `UNAVAILABLE`, `INTERNAL`, `UNKNOWN`, `RESOURCE_EXHAUSTED`,
  `PERMISSION_DENIED` and `UNAUTHENTICATED` to `PlacesProviderUnavailableException`, logging the last three at `ERROR`,
  and verify one `GooglePlacesServiceImplUnitTest` case per status code

## 5. Place service (city and venue-type rules)

- [x] 5.1 Add the `PlaceService` contract in `application/service/place` and verify `HexagonalArchitectureTest` passes
- [x] 5.2 Implement the non-city check and the city-membership filter (trim, case- and accent-insensitive) in
  `PlaceServiceImpl`, and verify `PlaceServiceUnitTest` covers a matching venue, a neighbouring-town venue, accent/case
  differences, a venue without locality and a non-city id
- [x] 5.3 Add the venue-type filter using the configured list, and verify `PlaceServiceUnitTest` keeps a restaurant,
  drops a shop and keeps a venue with one accepted type among several
- [x] 5.4 Check the default venue-type names against Google's "Table A" place types and verify every entry in
  `application.yaml` exists in that table

## 6. Use cases

- [x] 6.1 Add `SearchCitiesUseCase` with its command and result records, implement it in `infrastructure/usecase/place`,
  and verify `SearchCitiesUseCaseUnitTest` covers results, empty list and provider failure
- [x] 6.2 Add `SearchVenuesUseCase` with its command and result records, implement it, and verify
  `SearchVenuesUseCaseUnitTest` covers results, empty list, unknown city, non-city and provider failure

## 7. Web layer

- [x] 7.1 Add `CityResponse` and `VenueResponse` in `presentation/dto/place/response` and `PlaceResponseMapper`, and
  verify a mapper unit test shows `types` is not exposed
- [x] 7.2 Add a `GooglePlacesService` mock for the `testing` profile, following `FirebaseMockingConfiguration`, and
  verify no test reaches `places.googleapis.com`
- [x] 7.3 Add `PlaceController` with `GET /v1/places/cities` and query validation (`@NotBlank`, `@Size(2, 100)`),
  register `GET /v1/places/**` as authenticated in `WebSecurityConfiguration`, and verify
  `PlaceControllerIntegrationTest` covers 200, empty list, 400 blank query and 401
- [x] 7.4 Add `GET /v1/places?cityPlaceId=&query=` and verify `PlaceControllerIntegrationTest` covers 200, 400 missing
  city, 400 non-city, 404 unknown city, 503 provider unavailable and a Spanish `Accept-Language` error message, using
  the `TestRestClient` utilities

## 8. Review changes

- [x] 8.1 Call Google only through the library's API (`PlacesClient.searchText` / `getPlace`, `PlaceName`), with the field mask set through `PlacesSettings` in one search client and one details client, and verify `GooglePlacesConfigurationUnitTest` checks the mask of each client
- [x] 8.2 Translate the library's typed exceptions (`NotFoundException`, `InvalidArgumentException`, other `ApiException`s) to domain exceptions, and verify `GooglePlacesServiceUnitTest` covers each one
- [x] 8.3 Leave out venues that have not opened yet (`FUTURE_OPENING`), and verify `PlaceServiceUnitTest` and `PlaceControllerIntegrationTest` exclude them
- [x] 8.4 Mock the Google Places clients, their returned objects and their exceptions in `PlacesClientMock`, following `FirebaseAuthMock`, use it in every test, and verify no test references gRPC types
- [x] 8.5 Replace the configured venue-type list with the `VenueType` domain enum, mapped by `GooglePlacesAdapter` and used by the `PlaceServiceImpl` filter, and verify `GooglePlacesAdapterUnitTest` maps every constant and drops other Google types
- [x] 8.6 Keep provider vocabulary out of the domain: `VenueType` and `CityArea` (`isCity`) do not mention Google, and the Google type of each `VenueType` lives in an exhaustive `switch` in `GooglePlacesAdapter`, and verify `GooglePlacesAdapterUnitTest` maps every constant to Google and back

## 9. Integration checks

- [x] 9.1 Run `mvn verify -P'testing'` and verify all tests pass, `HexagonalArchitectureTest` included
- [x] 9.2 Check the JaCoCo report and verify line coverage is at least 60% on every new or modified class, noting any
  uncovered critical branch
- [ ] 9.3 Run `mvn spotless:apply` after the change is approved and verify `mvn spotless:check` passes

## Workflow follow-up

- Enable Places API (New) and provide `GOOGLE_PLACES_API_KEY` in each environment before deploying.
- Archive the change with `/openspec-archive-change` once it is reviewed and merged.

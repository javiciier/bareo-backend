# Spec Delta

## Purpose

Lets signed-in users find cities and the venues inside them, using an external places provider,
so that routes can be built from real, identifiable places.

## ADDED Requirements

### Requirement: Search cities by name

The system SHALL let a signed-in user search for cities by a text query. Each result MUST include
the city's place id and display name. Only places that are cities (administrative localities) are
returned.

#### Scenario: Matching cities are returned

- **WHEN** a signed-in user searches cities with a query that matches the name of a city
- **THEN** the system responds with status 200 and a list of cities
- **AND** each city includes its place id and its display name

#### Scenario: Non-city places are excluded

- **WHEN** a signed-in user searches cities with a query that also matches a venue, region or
  country
- **THEN** only results that are cities appear in the list

#### Scenario: No city matches

- **WHEN** a signed-in user searches cities with a query that matches no city
- **THEN** the system responds with status 200 and an empty list

### Requirement: Search venues within a city

The system SHALL let a signed-in user search venues by a text query inside a city given by its
place id. Each result MUST include the venue's place id, name, address, the display name of the
city it belongs to, and its business status.

#### Scenario: Matching venues in the city are returned

- **WHEN** a signed-in user searches venues in a city with a query that matches the name of a venue
  in that city
- **THEN** the system responds with status 200 and a list of venues
- **AND** each venue includes its place id, name, address, city name and business status

#### Scenario: No venue matches

- **WHEN** a signed-in user searches venues with a query that matches no venue in the city
- **THEN** the system responds with status 200 and an empty list

### Requirement: Venue results belong to the chosen city

The system SHALL return only venues located in the same administrative locality as the chosen
city. Venues in other localities MUST be left out, even when they are close by.

#### Scenario: Venue in a neighbouring town is excluded

- **GIVEN** the provider returns a venue located in town B, next to city A, for a search in city A
- **WHEN** a signed-in user searches venues in city A
- **THEN** that venue does not appear in the list

### Requirement: Venue results are food, drink and nightlife venues

The system SHALL return only venues whose provider place types include at least one of the
accepted venue types (for example bar, pub, night club, restaurant or café). Other places MUST be
left out, even when their name matches the query.

#### Scenario: Shop matching the query is excluded

- **GIVEN** the provider returns, for a search in city A, a shop in city A whose name matches the
  query
- **WHEN** a signed-in user searches venues in city A
- **THEN** that shop does not appear in the list

#### Scenario: Restaurant matching the query is returned

- **GIVEN** the provider returns, for a search in city A, a restaurant in city A whose name
  matches the query
- **WHEN** a signed-in user searches venues in city A
- **THEN** that restaurant appears in the list

### Requirement: Business status is reported for each venue

The system SHALL report each venue's business status as one of `OPERATIONAL`,
`CLOSED_TEMPORARILY` or `CLOSED_PERMANENTLY`. Closed venues MUST still be returned, so the client
can warn the user. Venues that have not opened yet MUST NOT be returned, because routes are made of
venues that users have already visited.

#### Scenario: Permanently closed venue is returned with its status

- **GIVEN** a venue matching the query is permanently closed
- **WHEN** a signed-in user searches venues in its city
- **THEN** the venue appears in the list with business status `CLOSED_PERMANENTLY`

#### Scenario: Temporarily closed venue is returned with its status

- **GIVEN** a venue matching the query is temporarily closed
- **WHEN** a signed-in user searches venues in its city
- **THEN** the venue appears in the list with business status `CLOSED_TEMPORARILY`

#### Scenario: Venue that has not opened yet is excluded

- **GIVEN** a venue matching the query has not opened yet
- **WHEN** a signed-in user searches venues in its city
- **THEN** that venue does not appear in the list

### Requirement: The city for a venue search must exist and be a city

The system SHALL reject a venue search whose city place id does not identify an existing place
that is a city.

#### Scenario: Unknown city place id

- **WHEN** a signed-in user searches venues with a city place id that does not exist
- **THEN** the system responds with status 404 and a translated error message

#### Scenario: Place id that is not a city

- **WHEN** a signed-in user searches venues with the place id of a venue or a country as the city
- **THEN** the system responds with status 400 and a translated error message

### Requirement: Search parameters are validated

The system SHALL reject a search whose text query is missing, blank, shorter than 2 characters or
longer than 100 characters, and a venue search without a city place id. The response MUST
identify the invalid parameter.

#### Scenario: Blank query

- **WHEN** a signed-in user searches cities with a blank query
- **THEN** the system responds with status 400 and a validation error for the query parameter

#### Scenario: Missing city place id

- **WHEN** a signed-in user searches venues without a city place id
- **THEN** the system responds with status 400 and a validation error for the city parameter

### Requirement: Results are localized to the request language

The system SHALL return names and addresses in the language of the request (English or Spanish),
falling back to English when the requested language is not supported.

#### Scenario: Spanish request

- **GIVEN** a city whose name is written differently in English and in Spanish
- **WHEN** a signed-in user searches that city with a request in Spanish
- **THEN** the city is returned with its Spanish name

#### Scenario: Unsupported language

- **WHEN** a signed-in user searches with a language other than English or Spanish
- **THEN** results are returned in English

### Requirement: Provider unavailability is reported clearly

The system SHALL respond with status 503 and a translated message, saying that the data could not
be retrieved and asking the user to try again later, when the places provider fails, times out or
cannot be reached.

#### Scenario: Provider does not respond

- **GIVEN** the places provider is unavailable
- **WHEN** a signed-in user searches cities or venues
- **THEN** the system responds with status 503 and the translated "try again later" message

### Requirement: Searches require a signed-in user

The system SHALL reject city and venue searches that are not authenticated.

#### Scenario: Anonymous request

- **WHEN** a request to search cities or venues has no valid authentication token
- **THEN** the system responds with status 401

### Requirement: Only place ids from the provider may be stored

The system SHALL NOT store any data received from the places provider other than place ids.
Place ids MAY be stored, so that a place can be looked up again in the provider later. Names,
addresses, business statuses and any other provider data MUST be used only to answer the current
request.

#### Scenario: Search leaves no stored data

- **WHEN** a signed-in user searches cities or venues
- **THEN** no provider data is written to the database

#### Scenario: Stored place keeps only its place id

- **GIVEN** a feature stores a place returned by the provider
- **WHEN** the place is written to the database
- **THEN** its place id is the only provider data stored

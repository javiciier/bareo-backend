# Proposal

## Why

Routes in Bareo are built from real bars and venues in a specific city. Before a user can build a
route, the client (the mobile or web application that calls this backend) needs a way to find the city and then the venues inside it. Today the backend has no
way to search for places, and the client never talks to Google directly: every lookup goes
through this backend. This change is the foundation the route features (drafts and publishing)
build on.

## What Changes

- Users can **search for a city by name** (for example, part of a city's name) and get back a list of matching
  cities, each with its Google place id and display name.
- Users can **search for venues by name inside a chosen city** (for example, a bar's name in the chosen city)
  and get back a list of venues. Each result includes its place id, name, address, the name of the
  city it belongs to, and whether it is open, temporarily closed or permanently closed.
- Only venues that actually belong to the chosen city are returned. A venue in a nearby town is
  not included.
- Only food, drink and nightlife venues are returned (bars, pubs, clubs, restaurants, cafés and
  similar). A shop or an office whose name matches the search is not included. The accepted
  venue types are defined in the code, as part of the domain.
- Names and addresses are returned in the language of the request (English or Spanish), so the
  same city is always spelled the same way within a request, even for cities whose name changes
  between languages.
- If Google cannot be reached, the user gets a clear, translated message saying the data could
  not be retrieved and asking them to try again later.
- Both searches require a signed-in user.
- The backend keeps Google's data only for the duration of the request. The only exception is the
  place id, which may be stored so that a place can be looked up again in Google later. This
  change does not store anything yet.

## Capabilities

### New Capabilities

- `place-search`: finding cities and venues (bars, clubs and similar) through an external places
  provider, filtered by city and localized to the request language.

### Modified Capabilities

None.

## Out of Scope

- Creating, editing, validating or publishing routes, which are covered by the later changes
  `add-route-drafts` and `add-route-publishing`.
- Storing place ids in the database. They are stored when places are added to a route, in
  `add-route-drafts`.
- Fetching the details of a single place by id. That is needed when reading routes and is covered
  in `add-route-drafts`.
- Searching by the user's location ("near me"), by distance, or on a map.
- Grouping several localities into one city (for example, villages around a city).
- Caching Google responses, or merging identical requests from several users.
- Ratings, discovery of other users' routes, and filters.
- Showing Google's attribution ("Powered by Google"). The client is responsible for that.

## Impact

- **New API**: `GET /v1/places/cities?query=…` and `GET /v1/places?cityPlaceId=…&query=…`, both
  authenticated.
- **New external dependency**: Google Places API (New), called through Google's official Java
  client library (`com.google.maps:google-maps-places`) with a server-side API key. The library
  is chosen over plain HTTP calls because later features will use more of this API. The key is supplied through configuration and never sent to the client.
- **Code**: a new places-provider contract in `application`, its Google implementation in
  `infrastructure`, search use cases, a controller, DTOs and mappers in `presentation`, new domain
  exceptions, and new messages in `messages_en.properties` and `messages_es.properties`.
- **Security configuration**: the new endpoints are registered as authenticated.
- **Tests**: a mock for the Google places provider, so that no test calls Google.

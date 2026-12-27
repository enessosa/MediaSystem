# Diagrams

PlantUML sources (`.puml`) with SVGs rendered in dark mode.

Re-render (from the repo root):

```bash
plantuml -tsvg --dark-mode docs/diagrams/*.puml
```

## MediaSystem – Component Overview
Overall architecture: React frontend → nginx → Spring Boot layers (config/api/service/provider/db) → Postgres and external APIs. Shows where resources end and entities begin.

![MediaSystem – Component Overview](architecture-component.svg)

Source: [architecture-component.puml](architecture-component.puml)

## Backend – Controllers, Services and Stores
Class diagram of the REST controllers, services and stores with their dependencies.

![Backend – Controllers, Services and Stores](backend-class.svg)

Source: [backend-class.puml](backend-class.puml)

## API – Resources and Actions
The resources the API sends and receives as JSON (`MediaItem`, `UserEntry`, `User`, `Codeword`) and the action bodies from `api.action`.

![API – Resources and Actions](api-resource-class.svg)

Source: [api-resource-class.puml](api-resource-class.puml)

## Persistence – Media and List Entries
How `MediaStore` converts `MediaItem` and `UserEntry` to and from their JPA entities.

![Persistence – Media and List Entries](media-persistence-class.svg)

Source: [media-persistence-class.puml](media-persistence-class.puml)

## Persistence – Accounts, Codeword and Roadmaps
`UserStore`, `CodewordStore` and `RoadmapStore` with their repositories and JPA entities.

![Persistence – Accounts, Codeword and Roadmaps](account-persistence-class.svg)

Source: [account-persistence-class.puml](account-persistence-class.puml)

## Provider Pattern
The `Provider` interface, its four implementations with their media types and auth styles, and the RestClient beans from `ProviderConfig`.

![Provider Pattern](provider-class.svg)

Source: [provider-class.puml](provider-class.puml)

## Search Media and Add to List
Sequence of `GET /media/search` (incl. 503/502 cases) and `POST /media/entries` with the two-level duplicate check in `MediaStore`.

![Search media and add to list](media-search-add-sequence.svg)

Source: [media-search-add-sequence.puml](media-search-add-sequence.puml)

## Deployment – docker-compose (runtime)
Runtime view of the three containers (nginx frontend, backend, Postgres), their ports and connections; image sources are listed in the legend.

![Deployment – docker-compose (runtime)](docker-deployment.svg)

Source: [docker-deployment.puml](docker-deployment.puml)

## Database Schema
ER diagram of the Postgres schema after Flyway migrations V1–V6.

![Database Schema](database-er.svg)

Source: [database-er.puml](database-er.puml)

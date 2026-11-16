# Diagrams

PlantUML sources (`.puml`) with SVGs rendered in dark mode.

Re-render (from the repo root):

```bash
plantuml -tsvg --dark-mode docs/diagrams/*.puml
```

## MediaSystem – Component Overview
Overall architecture: React frontend → nginx → Spring Boot layers (config/api/service/provider/db) → Postgres and external APIs.

![MediaSystem – Component Overview](architecture-component.svg)

Source: [architecture-component.puml](architecture-component.puml)

## Backend – Controllers, Services and Repositories
Class diagram of the REST controllers, services and Spring Data repositories with their dependencies.

![Backend – Controllers, Services and Repositories](backend-class.svg)

Source: [backend-class.puml](backend-class.puml)

## Provider Pattern
The `Provider` interface, its four implementations with their media types and auth styles, and the RestClient beans from `ProviderConfig`.

![Provider Pattern](provider-class.svg)

Source: [provider-class.puml](provider-class.puml)

## Search Media and Add to List
Sequence of `GET /media/search` (incl. 503/502 cases) and `POST /media/entries` with the two-level duplicate check.

![Search media and add to list](media-search-add-sequence.svg)

Source: [media-search-add-sequence.puml](media-search-add-sequence.puml)

## Deployment – docker-compose (runtime)
Runtime view of the three containers (nginx frontend, backend, Postgres), their ports and connections; image sources are listed in the legend.

![Deployment – docker-compose (runtime)](docker-deployment.svg)

Source: [docker-deployment.puml](docker-deployment.puml)

## Database Schema
ER diagram of the Postgres schema after Flyway migrations V1–V4.

![Database Schema](database-er.svg)

Source: [database-er.puml](database-er.puml)

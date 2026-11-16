# Diagrams

PlantUML sources (`.puml`) with rendered SVGs in a light (`<name>.svg`) and a dark (`<name>-dark.svg`) variant; GitHub shows the one matching the viewer's color scheme.

Re-render both (from the repo root):

```bash
plantuml -tsvg docs/diagrams/*.puml
for f in docs/diagrams/*.puml; do plantuml -tsvg --dark-mode -pipe < "$f" > "${f%.puml}-dark.svg"; done
```

## MediaSystem – Component Overview
Overall architecture: React frontend → nginx → Spring Boot layers (config/api/service/provider/db) → Postgres and external APIs.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="architecture-component-dark.svg">
  <img src="architecture-component.svg" alt="MediaSystem – Component Overview">
</picture>

Source: [architecture-component.puml](architecture-component.puml)

## Backend – Controllers, Services and Repositories
Class diagram of the REST controllers, services and Spring Data repositories with their dependencies.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="backend-class-dark.svg">
  <img src="backend-class.svg" alt="Backend – Controllers, Services and Repositories">
</picture>

Source: [backend-class.puml](backend-class.puml)

## Provider Pattern
The `Provider` interface, its four implementations with their media types and auth styles, and the RestClient beans from `ProviderConfig`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="provider-class-dark.svg">
  <img src="provider-class.svg" alt="Provider Pattern">
</picture>

Source: [provider-class.puml](provider-class.puml)

## Search Media and Add to List
Sequence of `GET /media/search` (incl. 503/502 cases) and `POST /media/entries` with the two-level duplicate check.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media-search-add-sequence-dark.svg">
  <img src="media-search-add-sequence.svg" alt="Search media and add to list">
</picture>

Source: [media-search-add-sequence.puml](media-search-add-sequence.puml)

## Deployment – docker-compose (runtime)
Runtime view of the three containers (nginx frontend, backend, Postgres), their ports and connections; image sources are listed in the legend.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docker-deployment-dark.svg">
  <img src="docker-deployment.svg" alt="Deployment – docker-compose (runtime)">
</picture>

Source: [docker-deployment.puml](docker-deployment.puml)

## Database Schema
ER diagram of the Postgres schema after Flyway migrations V1–V4.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="database-er-dark.svg">
  <img src="database-er.svg" alt="Database Schema">
</picture>

Source: [database-er.puml](database-er.puml)

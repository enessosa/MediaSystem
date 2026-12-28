<h1><img src="frontend/public/favicon.svg" alt="" width="40" align="top"> MediaSystem</h1>

[![Backend CI](https://github.com/enessosa/MediaSystem/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/enessosa/MediaSystem/actions/workflows/backend-ci.yml)
[![Frontend CI](https://github.com/enessosa/MediaSystem/actions/workflows/frontend-ci.yml/badge.svg)](https://github.com/enessosa/MediaSystem/actions/workflows/frontend-ci.yml)

A self-hosted web app for tracking media – anime, manga, series, movies, books and games. Search several external APIs at once, add what you find to your personal list and keep track of status, rating and notes.

This is primarily a **learning project**. The goal isn't just to ship a feature-complete app, but to practice the full lifecycle of a real system end to end:

- designing an architecture (layered, provider/repository interfaces, ADRs for the decisions that matter)
- building it properly (Java/Spring Boot backend, React/TypeScript frontend, Postgres, tested)
- running it in CI
- running and operating it myself (Docker, nginx as reverse proxy)

It is meant to be run locally or privately for yourself and a few friends – there is no public instance. My own instance is currently used by 4 people.

| Search | My list |
|---|---|
| ![Search](Documentation/Screenshots/search.png) | ![My list](Documentation/Screenshots/my-list.png) |

## Features

<table>
  <tr>
    <td width="50%" valign="top"><b>Search across providers</b><br>AniList (anime, manga), TMDB (series, movies), RAWG (games) and OpenLibrary (books) in one search, optionally filtered by media type. Results already on your list are marked.</td>
    <td width="50%" valign="top"><b>Personal list</b><br>Status (planned / in progress / completed / dropped), a rating from 1 to 10 and notes per entry. Filter by status and type, sort by date or rating.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><b>Roadmap</b><br>A canvas like in Obsidian to plan in which order you consume your media: cover cards connected by arrows, notes pinned with dashed lines. One overview roadmap plus an independent one per media type.</td>
    <td width="50%" valign="top"><b>Detail pages</b><br>For search results and your own entries. Things no provider knows can be added by hand.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><b>Accounts</b><br>Registration, login via server-side session, change password, delete account (including your whole list).</td>
    <td width="50%" valign="top"><b>Signup cap</b><br>The first 10 users can register freely. After that an invite codeword is required, if the admin has set one.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><b>Admin</b><br>The first registered user becomes admin and can view, change or remove the codeword in the account settings.</td>
    <td width="50%" valign="top"><b>Works on phones</b><br>The web UI adapts to narrow screens (from 320px wide) without changing the desktop layout.</td>
  </tr>
</table>

## Tech Stack

**Backend**

![Java 25](https://img.shields.io/badge/Java%2025-E76F00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot%204-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

**Frontend**

![React 19](https://img.shields.io/badge/React%2019-20232A?style=for-the-badge&logo=react&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?style=for-the-badge&logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-646CFF?style=for-the-badge&logo=vite&logoColor=white)
![React Router](https://img.shields.io/badge/React%20Router-CA4245?style=for-the-badge&logo=reactrouter&logoColor=white)
![Primer React](https://img.shields.io/badge/Primer%20React-24292F?style=for-the-badge&logo=github&logoColor=white)

**Database**

![Postgres 17](https://img.shields.io/badge/Postgres%2017-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)

**External APIs**

![AniList](https://img.shields.io/badge/AniList-02A9FF?style=for-the-badge&logo=anilist&logoColor=white)
![TMDB](https://img.shields.io/badge/TMDB-01B4E4?style=for-the-badge&logo=themoviedatabase&logoColor=white)
![RAWG](https://img.shields.io/badge/RAWG-151515?style=for-the-badge)
![OpenLibrary](https://img.shields.io/badge/OpenLibrary-8B5E3C?style=for-the-badge)

**CI and deployment**

![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![nginx](https://img.shields.io/badge/nginx-009639?style=for-the-badge&logo=nginx&logoColor=white)

Login uses server-side sessions with CSRF protection.

## Getting Started

With [Docker](https://www.docker.com/) installed, clone the repository and run:

```bash
cp .env.example .env            # optional: add your TMDB and RAWG keys
docker compose up -d --build
```

Open `http://localhost:8580` and register right away: **the first account becomes admin.**

The full guide covers API keys, updates and backups: **[Getting Started →](Documentation/Getting-Started.md)**

- [Deploy on a server or NAS](Documentation/Getting-Started.md#deploy-on-a-server-or-nas) with prebuilt images, no source code needed
- [Development setup](Documentation/Getting-Started.md#development-setup) with hot reload
- [Running the checks](Documentation/Getting-Started.md#running-the-checks)

## Project Structure

```
backend/         Spring Boot API (controllers, services, providers, JPA entities, Flyway migrations)
frontend/        React + TypeScript single-page app (pages, components, API client)
Documentation/   ADRs, UML/ER diagrams, screenshots
learn-progress/  short write-ups of concepts I learned along the way
```

## Architecture

![Architecture](docs/diagrams/architecture-component.svg)

External API integrations sit behind a `Provider` interface, so the service layer never depends on a specific provider and adding or removing an API only touches the implementation layer – see [ADR-002](Documentation/ADRs/ADR-002.md).

### Architecture decisions

The decisions that matter are recorded as [ADRs](Documentation/ADRs), with the alternatives and the trade-offs.

| | Decision | In short |
|---|---|---|
| 001 | [CI from day one](Documentation/ADRs/ADR-001.md) | GitHub Actions runs the tests, so faulty code does not reach main by mistake. |
| 002 | [Layers and interfaces](Documentation/ADRs/ADR-002.md) | A new or removed provider never touches the service layer. |
| 003 | [Postgres](Documentation/ADRs/ADR-003.md) | Strict constraints that fit the domain model, and well documented for Spring Boot. |
| 004 | [Flyway for migrations](Documentation/ADRs/ADR-004.md) | Plain SQL that is easy to write and review, with almost no configuration. |
| 005 | [Sessions first, JWT later](Documentation/ADRs/ADR-005.md) | Working auth early on. The move to JWT was dropped later, see ADR-012. |
| 006 | [Primer React for the UI](Documentation/ADRs/ADR-006.md) | Accessible components in GitHub's look, so the focus stays on learning React. |
| 007 | [No public hosting](Documentation/ADRs/ADR-007.md) | Local or private only. Legal duties and upkeep don't pay off for a learning project. |
| 008 | [First user becomes admin](Documentation/ADRs/ADR-008.md) | Registration stays open as long as the admin has not set a codeword. |
| 009 | [nginx as reverse proxy](Documentation/ADRs/ADR-009.md) | Frontend and API share one origin, so CORS is no longer needed. |
| 010 | [Prebuilt images](Documentation/ADRs/ADR-010.md) | Servers pull finished images from GitHub instead of building the source code. |
| 011 | [Accounts without email](Documentation/ADRs/ADR-011.md) | The address was stored but never used, so it was removed. |
| 012 | [Sessions stay, no JWT](Documentation/ADRs/ADR-012.md) | One private backend gains nothing from tokens, and ending a session works immediately. |

### Current diagrams

These diagrams are generated from the current code as PlantUML sources in [`docs/diagrams`](docs/diagrams) (overview: [`docs/diagrams/README.md`](docs/diagrams/README.md)). Unlike the [planning diagrams](Documentation/Diagrams/README.md), they describe the system as it is implemented.

<table>
  <tr>
    <td align="center"><a href="docs/diagrams/architecture-component.svg"><img src="docs/diagrams/architecture-component.svg" width="240" alt="Component overview"></a><br>Component overview<br><sub><a href="docs/diagrams/architecture-component.puml">source</a></sub></td>
    <td align="center"><a href="docs/diagrams/backend-class.svg"><img src="docs/diagrams/backend-class.svg" width="240" alt="Backend classes"></a><br>Backend classes<br><sub><a href="docs/diagrams/backend-class.puml">source</a></sub></td>
    <td align="center"><a href="docs/diagrams/provider-class.svg"><img src="docs/diagrams/provider-class.svg" width="240" alt="Provider pattern"></a><br>Provider pattern<br><sub><a href="docs/diagrams/provider-class.puml">source</a></sub></td>
  </tr>
  <tr>
    <td align="center"><a href="docs/diagrams/media-search-add-sequence.svg"><img src="docs/diagrams/media-search-add-sequence.svg" width="240" alt="Search and add to list"></a><br>Sequence – search and add to list<br><sub><a href="docs/diagrams/media-search-add-sequence.puml">source</a></sub></td>
    <td align="center"><a href="docs/diagrams/docker-deployment.svg"><img src="docs/diagrams/docker-deployment.svg" width="240" alt="Deployment"></a><br>Deployment (docker-compose)<br><sub><a href="docs/diagrams/docker-deployment.puml">source</a></sub></td>
    <td align="center"><a href="docs/diagrams/database-er.svg"><img src="docs/diagrams/database-er.svg" width="240" alt="Database schema"></a><br>Database schema (ER)<br><sub><a href="docs/diagrams/database-er.puml">source</a></sub></td>
  </tr>
</table>

Click a diagram to open it in full size.

## Planning & Design

Before writing any code, I deliberately spent time designing the system: modeling the domain, mapping out workflows, and thinking through the architecture and deployment up front rather than figuring it out along the way.

**[See how it looked in the plan →](Documentation/Diagrams/README.md)** (use cases, components, classes, packages, sequence, deployment, ER and activity diagrams)

The system has changed in some places since then, so the code is the source of truth where they differ.

## What I Learned

### Technical

- **Spring Security beyond the defaults:** server-side sessions, how a session cookie turns back into an `Authentication` on every request, cookie-based CSRF protection for a single-page app, CORS with credentials, and role-based authorization with a second layer (`@PreAuthorize`) as defense in depth.
- **JPA/Hibernate pitfalls:** lazy loading and `LazyInitializationException`, why service methods need `@Transactional`, single-table inheritance (`Admin extends User`), and why entities should never be returned directly (DTOs instead of leaking `passwordHash`).
- **Designing for change:** the provider pattern behind an interface made adding a fourth external API (RAWG) a matter of one new class, without touching the service layer.
- **Working with external APIs:** four different auth styles (Bearer header, query key, GraphQL, none), mapping inconsistent responses onto one domain model, and handling failures like a missing key or a provider that is down.
- **Schema migrations** with Flyway instead of letting Hibernate generate the database.
- **React and TypeScript from zero:** components, state, hooks, context, routing, and connecting a frontend to a real backend.
- **Testing:** unit tests with Mockito (including surprises like mocks not running an interface's `default` methods), security tests with MockMvc, and a CI pipeline that runs them on every push.

### Beyond the code

- **A project is iterative, no matter how much you plan.** I planned a lot up front (use cases, diagrams, ADRs) and it was worth it, but the result still looks different from the plan. Requirements changed, a first frontend was thrown away, and decisions like the signup rule were revised once I actually used the app.
- **Writing decisions down pays off.** ADRs force you to name the alternatives and the trade-offs. When a decision is revisited later, you know why it was made in the first place.
- **Every decision has a price, and sometimes you only see it later.** I chose to let the whole search fail if one provider fails, so the user never gets an incomplete result. When AniList went down because of the php exploit, the cost of that became very concrete.
- **Building something and running it are two different things.** Hosting publicly would have meant an imprint, GDPR obligations for other people's data, backups and updates. Deciding against it was a real decision, not giving up.
- **Scope is something you have to manage actively.** There is always one more feature or edge case; knowing what is good enough for now is part of the work.
- **AI is a tool, not a replacement for understanding.** I used Claude to explain concepts and to write parts of the code. It made me faster, but only where I understood what it produced. The parts I wrote myself are the parts I learned the most from.

## Use of AI

How AI tools were used in this project is documented in [Documented Use of AI](<Documentation/Documented Use of AI.md>).

The **Roadmap** tab was implemented entirely by AI (Claude). This applies only to this one feature.

## License

[MIT](LICENSE) © 2026 Enes Sadi

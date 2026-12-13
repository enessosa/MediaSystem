-- Roadmaps: pro Nutzer eine allgemeine Roadmap (ALL) und je Medientyp eine eigene.
-- Der Inhalt (Karten, Pfeile, Notizen und ihre Positionen) gehört nur dem Frontend-Canvas und wird
-- deshalb als JSON-Dokument gespeichert statt in eigenen Tabellen.
CREATE TABLE roadmap (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    scope      VARCHAR(20) NOT NULL CHECK (scope IN ('ALL', 'ANIME', 'MANGA', 'BOOK', 'SERIES', 'MOVIE', 'GAME')),
    content    TEXT        NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_roadmap UNIQUE (user_id, scope)
);

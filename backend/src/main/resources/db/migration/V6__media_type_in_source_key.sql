-- TMDB vergibt IDs für Filme und Serien getrennt, dieselbe ID kann also zwei verschiedene Medien meinen.
-- Deshalb gehört der Medientyp mit in den Schlüssel. Bestehende Quellen übernehmen ihn von ihrem Medium.
ALTER TABLE media_source ADD COLUMN media_type VARCHAR(20);

UPDATE media_source
SET media_type = media_item.media_type
FROM media_item
WHERE media_item.id = media_source.media_item_id;

ALTER TABLE media_source ALTER COLUMN media_type SET NOT NULL;

ALTER TABLE media_source DROP CONSTRAINT uq_media_source;
ALTER TABLE media_source ADD CONSTRAINT uq_media_source UNIQUE (source_type, external_id, media_type);

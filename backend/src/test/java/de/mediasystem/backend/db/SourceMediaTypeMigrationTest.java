package de.mediasystem.backend.db;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Spielt V6 in einem eigenen Schema auf eine Datenbank mit Bestandsdaten ein (Stand V5). */
@SpringBootTest
class SourceMediaTypeMigrationTest {

    private static final String SCHEMA = "migration_v6_test";

    @Autowired
    private DataSource dataSource;

    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        jdbc = JdbcClient.create(dataSource);
        flyway("5").clean();
        flyway("5").migrate();
    }

    @AfterEach
    void tearDown() {
        flyway("6").clean();
    }

    @Test
    void migrationKeepsExistingDataAndAllowsSameIdForMovieAndSeries() {
        execute("INSERT INTO S.app_user (username, password_hash, role) VALUES ('enes', 'hash', 'USER')");
        execute("""
                INSERT INTO S.media_item (title, media_type) VALUES
                    ('Serie', 'SERIES'), ('Film', 'MOVIE'), ('Anime', 'ANIME'), ('Buch', 'BOOK'), ('Spiel', 'GAME'),
                    ('Eigener Eintrag 1', 'BOOK'), ('Eigener Eintrag 2', 'BOOK')""");
        execute("""
                INSERT INTO S.media_source (media_item_id, source_type, external_id)
                SELECT id, CASE title WHEN 'Anime' THEN 'ANILIST' WHEN 'Buch' THEN 'OPENLIBRARY'
                                      WHEN 'Spiel' THEN 'RAWG' WHEN 'Serie' THEN 'TMDB' WHEN 'Film' THEN 'TMDB'
                                      ELSE 'MANUAL' END,
                       CASE title WHEN 'Serie' THEN '42' WHEN 'Film' THEN '603' WHEN 'Anime' THEN '42'
                                  WHEN 'Buch' THEN '/works/OL1W' WHEN 'Spiel' THEN '42' END
                FROM S.media_item""");
        execute("""
                INSERT INTO S.user_entry (user_id, media_item_id, status, rating, note)
                SELECT u.id, m.id, 'COMPLETED', 9, 'Notiz zu ' || m.title FROM S.app_user u, S.media_item m""");
        List<Map<String, Object>> sourcesBefore = rows("SELECT id, media_item_id, source_type, external_id"
                + " FROM S.media_source ORDER BY id");
        List<Map<String, Object>> entriesBefore = rows("SELECT * FROM S.user_entry ORDER BY id");

        flyway("6").migrate();

        assertThat(sourcesBefore).hasSize(7);
        assertThat(rows("SELECT id, media_item_id, source_type, external_id FROM S.media_source ORDER BY id"))
                .isEqualTo(sourcesBefore);
        assertThat(rows("SELECT * FROM S.user_entry ORDER BY id")).isEqualTo(entriesBefore);
        assertThat(rows("SELECT s.id FROM S.media_source s JOIN S.media_item m ON m.id = s.media_item_id"
                + " WHERE s.media_type <> m.media_type")).isEmpty();

        // Film mit der ID der vorhandenen Serie geht jetzt, dieselbe Serie ein zweites Mal weiterhin nicht.
        addTmdbSource("Film", "42", "MOVIE");
        assertThatThrownBy(() -> addTmdbSource("Serie", "42", "SERIES")).isInstanceOf(DuplicateKeyException.class);
    }

    private void addTmdbSource(String title, String externalId, String mediaType) {
        execute("INSERT INTO S.media_source (media_item_id, source_type, external_id, media_type)"
                + " SELECT id, 'TMDB', '" + externalId + "', '" + mediaType + "' FROM S.media_item"
                + " WHERE title = '" + title + "'");
    }

    private void execute(String sql) {
        jdbc.sql(sql.replace("S.", SCHEMA + ".")).update();
    }

    private List<Map<String, Object>> rows(String sql) {
        return jdbc.sql(sql.replace("S.", SCHEMA + ".")).query().listOfRows();
    }

    private Flyway flyway(String target) {
        return Flyway.configure().dataSource(dataSource).schemas(SCHEMA).locations("classpath:db/migration")
                .target(target).cleanDisabled(false).load();
    }
}

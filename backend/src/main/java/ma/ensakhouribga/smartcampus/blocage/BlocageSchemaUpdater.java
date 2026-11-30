package ma.ensakhouribga.smartcampus.blocage;

import java.sql.Statement;
import java.sql.ResultSet;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class BlocageSchemaUpdater implements ApplicationRunner {

    private static final String CONTRAINTE = "blocages_sans_chevauchement_actif";

    private final JdbcTemplate jdbc;

    BlocageSchemaUpdater(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            if (!"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())) {
                return null;
            }
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE EXTENSION IF NOT EXISTS btree_gist");
                boolean existe;
                try (ResultSet result = statement.executeQuery(
                        "SELECT EXISTS (SELECT 1 FROM pg_constraint "
                                + "WHERE conname = '" + CONTRAINTE + "' "
                                + "AND conrelid = 'blocages'::regclass)")) {
                    result.next();
                    existe = result.getBoolean(1);
                }
                if (!existe) {
                    statement.execute("""
                            ALTER TABLE blocages
                            ADD CONSTRAINT blocages_sans_chevauchement_actif
                            EXCLUDE USING gist (
                                espace_id WITH =,
                                tsrange(debut, fin, '[)') WITH &&
                            )
                            WHERE (leve_le IS NULL)
                            """);
                }
            }
            return null;
        });
    }
}

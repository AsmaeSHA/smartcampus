package ma.ensakhouribga.smartcampus.reservation;

import jakarta.annotation.PostConstruct;
import java.sql.Statement;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * SC-195 : Hibernate (ddl-auto=update) n'ajoute pas les nouvelles valeurs d'enum dans la contrainte
 * CHECK d'une table existante. Sans cette mise à jour, enregistrer le statut TERMINEE échouerait
 * sur une base PostgreSQL déjà créée. Même principe que EspaceSchemaUpdater.
 */
@Component
class ReservationSchemaUpdater {

    private final JdbcTemplate jdbc;

    ReservationSchemaUpdater(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    void mettreAJourContrainteStatut() {
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            if (!"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())) {
                return null;
            }
            try (Statement statement = connection.createStatement()) {
                // IF EXISTS : sur une base neuve, la table n'existe pas encore et Hibernate la crée
                // directement avec la bonne contrainte.
                statement.execute("""
                        ALTER TABLE IF EXISTS reservations DROP CONSTRAINT IF EXISTS reservations_statut_check
                        """);
                statement.execute("""
                        ALTER TABLE IF EXISTS reservations ADD CONSTRAINT reservations_statut_check
                        CHECK (statut IN ('EN_ATTENTE', 'CONFIRMEE', 'REFUSEE', 'ANNULEE', 'TERMINEE'))
                        """);
            }
            return null;
        });
    }
}

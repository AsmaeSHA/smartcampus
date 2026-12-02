package ma.ensakhouribga.smartcampus.reservation;

import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * SC-131 : toutes les 15 minutes, les réservations confirmées dont l'heure de fin est passée
 * passent au statut TERMINEE. Elles restent visibles dans l'historique du demandeur.
 */
@Component
public class ReservationTerminaison {

    private static final Logger LOG = LoggerFactory.getLogger(ReservationTerminaison.class);

    private final ReservationService reservationService;

    public ReservationTerminaison(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** Première exécution 1 minute après le démarrage, puis toutes les 15 minutes. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 15 * 60_000)
    public void terminer() {
        int nombre = reservationService.terminerReservationsPassees(LocalDateTime.now());
        if (nombre > 0) {
            LOG.info("{} réservation(s) passée(s) au statut TERMINEE", nombre);
        }
    }
}

package ma.ensakhouribga.smartcampus.admin;

import java.time.LocalDateTime;
import java.util.List;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.StatutEspace;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.reservation.StatutReservation;
import ma.ensakhouribga.smartcampus.signalement.SignalementRepository;
import ma.ensakhouribga.smartcampus.signalement.StatutSignalement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TableauDeBordService {

    private final ReservationRepository reservations;
    private final SignalementRepository signalements;
    private final EspaceRepository espaces;

    public TableauDeBordService(
            ReservationRepository reservations,
            SignalementRepository signalements,
            EspaceRepository espaces) {
        this.reservations = reservations;
        this.signalements = signalements;
        this.espaces = espaces;
    }

    @Transactional(readOnly = true)
    public TableauDeBordResume charger() {
        LocalDateTime maintenant = LocalDateTime.now();
        return new TableauDeBordResume(
                reservations.countByStatut(StatutReservation.EN_ATTENTE),
                reservations.countByStatutAndDebutGreaterThanEqualAndDebutLessThan(
                        StatutReservation.CONFIRMEE, maintenant, maintenant.plusDays(7)),
                signalements.countByStatutIn(List.of(StatutSignalement.OUVERT, StatutSignalement.EN_COURS)),
                espaces.countByStatut(StatutEspace.MAINTENANCE));
    }
}

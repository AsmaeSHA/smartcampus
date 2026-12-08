package ma.ensakhouribga.smartcampus.admin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.reservation.StatutReservation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatistiquesReservationsService {

    private final ReservationRepository reservations;

    public StatistiquesReservationsService(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    @Transactional(readOnly = true)
    public StatistiquesReservationsResume calculer(LocalDate debut, LocalDate fin) {
        LocalDateTime debutInclus = debut.atStartOfDay();
        LocalDateTime finExclus = fin.plusDays(1).atStartOfDay();
        var parMois = reservations.compterParMois(debutInclus, finExclus).stream()
                .map(ligne -> new StatistiquesReservationsResume.ParMois(
                        ligne.getAnnee(), ligne.getMois(), ligne.getNombreReservations()))
                .toList();
        List<StatistiquesReservationsResume.ParEspace> parEspace =
                reservations.compterParEspace(debutInclus, finExclus).stream()
                        .map(ligne -> new StatistiquesReservationsResume.ParEspace(
                                ligne.getEspaceId(), ligne.getNomEspace(), ligne.getNombreReservations()))
                        .toList();
        var parStatut = reservations.compterParStatut(debutInclus, finExclus).stream()
                .map(ligne -> new StatistiquesReservationsResume.ParStatut(
                        ligne.getStatut(), ligne.getNombreReservations()))
                .toList();

        Map<StatutReservation, Long> nombresParStatut = parStatut.stream()
                .collect(Collectors.toMap(
                        StatistiquesReservationsResume.ParStatut::statut,
                        StatistiquesReservationsResume.ParStatut::nombreReservations));
        long refusees = nombresParStatut.getOrDefault(StatutReservation.REFUSEE, 0L);
        long denominator = refusees
                + nombresParStatut.getOrDefault(StatutReservation.CONFIRMEE, 0L)
                + nombresParStatut.getOrDefault(StatutReservation.TERMINEE, 0L);
        double tauxRefus = denominator == 0 ? 0.0 : (double) refusees / denominator;

        return new StatistiquesReservationsResume(
                debut,
                fin,
                parMois,
                parEspace,
                parStatut,
                parEspace.stream().limit(5).toList(),
                tauxRefus);
    }
}

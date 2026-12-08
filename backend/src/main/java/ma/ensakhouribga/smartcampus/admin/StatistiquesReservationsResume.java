package ma.ensakhouribga.smartcampus.admin;

import java.time.LocalDate;
import java.util.List;
import ma.ensakhouribga.smartcampus.reservation.StatutReservation;

public record StatistiquesReservationsResume(
        LocalDate debut,
        LocalDate fin,
        List<ParMois> parMois,
        List<ParEspace> parEspace,
        List<ParStatut> parStatut,
        List<ParEspace> top5Espaces,
        double tauxRefus) {

    public record ParMois(int annee, int mois, long nombreReservations) {
    }

    public record ParEspace(Long espaceId, String nomEspace, long nombreReservations) {
    }

    public record ParStatut(StatutReservation statut, long nombreReservations) {
    }
}

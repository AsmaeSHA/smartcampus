package ma.ensakhouribga.smartcampus.reservation;

import java.time.LocalDateTime;

public record ReservationResume(
        Long id,
        Long espaceId,
        String espaceCode,
        String espaceNom,
        Long demandeurId,
        String demandeurPrenom,
        String demandeurNom,
        String demandeurEmail,
        LocalDateTime debut,
        LocalDateTime fin,
        String justification,
        StatutReservation statut,
        String raisonAnnulation,
        LocalDateTime creeLe,
        LocalDateTime annuleeLe,
        String motifDecision,
        LocalDateTime decideLe,
        String decidePar) {

    static ReservationResume depuis(Reservation reservation) {
        return new ReservationResume(
                reservation.getId(),
                reservation.getEspace().getId(),
                reservation.getEspace().getCode(),
                reservation.getEspace().getNom(),
                reservation.getDemandeur().getId(),
                reservation.getDemandeur().getPrenom(),
                reservation.getDemandeur().getNom(),
                reservation.getDemandeur().getEmail(),
                reservation.getDebut(),
                reservation.getFin(),
                reservation.getJustification(),
                reservation.getStatut(),
                reservation.getRaisonAnnulation(),
                reservation.getCreeLe(),
                reservation.getAnnuleeLe(),
                reservation.getMotifDecision(),
                reservation.getDecideLe(),
                nomComplet(reservation.getDecidePar()));
    }

    /** Prénom et nom de l'administrateur qui a décidé, ou rien si la demande n'est pas encore traitée. */
    private static String nomComplet(ma.ensakhouribga.smartcampus.user.User utilisateur) {
        return utilisateur == null ? null : utilisateur.getPrenom() + " " + utilisateur.getNom();
    }
}
